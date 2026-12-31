package eu.kanade.tachiyomi.ui.player.cast.dlna

import android.content.Context
import android.os.SystemClock
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.ui.player.cast.CastEpisodeInfo
import eu.kanade.tachiyomi.ui.player.cast.CastProxyService
import eu.kanade.tachiyomi.ui.player.cast.EpisodeCastSender
import eu.kanade.tachiyomi.ui.player.cast.LostCast
import eu.kanade.tachiyomi.ui.player.cast.components.ConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.relativeSeekTarget
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import logcat.LogPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.tail.TLMR
import java.io.IOException

/** What the controls show for the video on the TV. */
internal data class DlnaMedia(val title: String, val subtitle: String, val imageUrl: String?) {
    /** The name the renderer shows for the video. */
    val displayName: String get() = subtitle.ifEmpty { title }

    companion object {
        fun of(episode: CastEpisodeInfo) = DlnaMedia(
            title = episode.animeTitle,
            subtitle = episode.episodeName,
            imageUrl = episode.artwork?.localModel,
        )
    }
}

/**
 * The DLNA session: sends videos to a renderer, serves them on the LAN and follows their playback.
 * App-wide like the direct cast session, so playback goes on after the player closes.
 *
 * The renderer only plays one video and knows at most the one after it, so the queue lives here.
 * About a minute before an episode ends, the next one is resolved and announced to the renderer
 * with SetNextAVTransportURI. When the renderer lacks it, or stops at the end anyway, the next
 * episode is loaded as soon as the stop is noticed.
 */
@Inject
@SingleIn(AppScope::class)
class DlnaPlayback(context: Context) {

    internal data class State(
        val renderer: DlnaRenderer? = null,
        val connecting: DlnaRenderer? = null,
        val media: DlnaMedia? = null,
        val busy: Boolean = false,
        val failed: Boolean = false,
        val videoUnavailable: Boolean = false,
        val transportState: String = "",
        val positionSeconds: Double = 0.0,
        /** [SystemClock.elapsedRealtime] when [positionSeconds] was read from the renderer. */
        val positionReadAtMs: Long = 0,
        val durationSeconds: Double = 0.0,
        val queue: DlnaQueue = DlnaQueue(),
        val volume: Float = 1f,
        val muted: Boolean = false,
        /** Where the TV stopped the video; Play loads it again from there. */
        val stoppedAtSeconds: Double? = null,
        /** The renderer that stopped answering, whose video and queue wait here until it is back. */
        val lostRenderer: DlnaRenderer? = null,
    ) {
        val isPlaying get() = transportState == "PLAYING"

        /**
         * Whether a video is loading, playing or paused, so a new one waits in the queue. One that
         * ended, failed or was stopped leaves the renderer free.
         */
        val hasActiveVideo
            get() = busy || (media != null && !failed && !videoUnavailable && transportState !in IDLE_STATES)

        /** Where the video is at [nowMs], between two answers of the renderer. */
        fun positionAt(nowMs: Long) = interpolatedPosition(
            positionSeconds,
            positionReadAtMs,
            nowMs,
            isPlaying,
            durationSeconds,
        )
    }

    /** An episode already served and announced to the renderer as the one after the current. */
    private class PreparedNext(
        val itemId: Int,
        val served: ServedVideo,
        val startSeconds: Double,
    )

    private class ServedEpisode(val served: ServedVideo, val startSeconds: Double)

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutableState = MutableStateFlow(State())
    internal val state: StateFlow<State> = mutableState.asStateFlow()
    private val videoServer = DlnaVideoServer(appContext)
    private val progress = DlnaProgressSaver(appContext)
    private val episodes by lazy { EpisodeCastSender(appContext) }
    private var playing: ServedVideo? = null
    private var prepared: PreparedNext? = null
    private var setNextUnsupported = false
    private var statusJob: Job? = null
    private var prepareJob: Job? = null
    private var operation: Job? = null

    /** Whether the renderer was given another link since [playFrom] began, so it no longer plays the old one. */
    private var rendererReplaced = false

    private val keepsLostCast get() = appContext.appGraph.playerPreferences.castKeepQueueOnDrop().get()

    internal val lostCast: Flow<LostCast?> = state.map { state ->
        state.lostRenderer?.let {
            LostCast(
                backend = ConnectedCast.DLNA,
                deviceName = (state.connecting ?: it).name,
                connecting = state.busy,
                title = state.media?.title.orEmpty(),
                subtitle = state.media?.subtitle.orEmpty(),
                imageUrl = state.media?.imageUrl,
                positionSeconds = state.positionSeconds,
                durationSeconds = state.durationSeconds,
            )
        }
    }.distinctUntilChanged()

    private val autoplayNext get() = appContext.appGraph.playerPreferences.dlnaAutoplayNext().get()

    internal fun send(
        renderer: DlnaRenderer,
        item: DlnaQueueItem,
        startSeconds: Double,
        getVideo: suspend () -> Video?,
        source: () -> AnimeHttpSource?,
        onPlaying: () -> Unit,
    ): Job? {
        if (state.value.busy) return null
        mutableState.update { it.copy(connecting = renderer) }
        keepServingInBackground()
        return operate {
            val video = getVideo()
            if (video == null || !videoServer.canServe(video)) {
                mutableState.update { it.copy(videoUnavailable = true) }
                return@operate
            }
            val previous = state.value.renderer
            if (previous != null && previous.endpoint != renderer.endpoint) {
                leaveCurrent(finished = false)
                runCatching { DlnaClient.stop(previous) }
                endSession()
            }
            val ready = ServedEpisode(videoServer.serve(video, source()), startSeconds)
            rendererReplaced = false
            try {
                startOnRenderer(renderer, item, ready)
            } catch (e: Exception) {
                ready.served.stop()
                if (e !is CancellationException && rendererReplaced &&
                    state.value.renderer?.endpoint == renderer.endpoint
                ) {
                    leaveCurrent(finished = false)
                    stopFailedLink(renderer, state.value.queue.playNow(item).markFailed(item.id))
                }
                throw e
            }
            leaveCurrent(finished = false)
            commit(renderer, state.value.queue.playNow(item), ready)
            onPlaying()
        }
    }

    /** Adds [item] after the videos already queued. */
    internal fun enqueue(item: DlnaQueueItem) = updateQueue { it.append(item) }

    /**
     * Picks [renderer] for the episodes sent next, as connecting does for a cast device. DLNA has no
     * session of its own, so nothing reaches the TV until something is sent.
     */
    internal fun select(renderer: DlnaRenderer) {
        if (state.value.lostRenderer != null) return resumeOn(renderer)
        val current = state.value.renderer
        if (current?.endpoint == renderer.endpoint) return
        if (state.value.busy) return
        mutableState.update { it.copy(connecting = renderer) }
        operate {
            // Fails here, while the sheet shows the TV, if it's off or no longer answering.
            DlnaClient.transportState(renderer)
            if (current != null && state.value.media != null) {
                leaveCurrent(finished = false)
                runCatching { DlnaClient.stop(current) }
            }
            endSession()
            mutableState.update { it.copy(renderer = renderer) }
            refreshVolume(renderer)
        }
    }

    /** Whether the last [send] reached the TV. */
    internal val lastSendSucceeded get() = state.value.run { media != null && !failed && !videoUnavailable }

    /** Connects to the lost renderer again and continues its video, see [resumeOn]. */
    fun reconnect() {
        resumeOn(state.value.lostRenderer ?: return)
    }

    /**
     * Continues the lost video on [renderer], unless that one never stopped playing it. The video and the
     * queue stay as they are when it can't be reached.
     */
    private fun resumeOn(renderer: DlnaRenderer) {
        if (state.value.busy) return
        mutableState.update { it.copy(connecting = renderer) }
        keepServingInBackground()
        operate {
            try {
                val found = findAnswering(renderer)
                val position = DlnaClient.position(found)
                if (position.state in ACTIVE_STATES && DlnaClient.sameUri(position.trackUri, playing?.url)) {
                    mutableState.update { it.copy(renderer = found, lostRenderer = null) }
                    publish(position)
                    followStatus(found)
                } else {
                    reload(found)
                }
            } catch (e: IOException) {
                appContext.toast(TLMR.strings.cast_connection_error)
                throw e
            }
        }
    }

    /** [renderer] itself, or where it is now if its address changed. */
    private suspend fun findAnswering(renderer: DlnaRenderer): DlnaRenderer = try {
        DlnaClient.transportState(renderer)
        renderer
    } catch (e: IOException) {
        DlnaClient.discover(appContext).firstOrNull { it.name == renderer.name && it.model == renderer.model }
            ?: throw e
    }

    /** Loads the current video again where it was, through the link it had while that one still works. */
    private suspend fun reload(renderer: DlnaRenderer) {
        val queue = state.value.queue
        val item = queue.current ?: return
        val startSeconds = state.value.run { stoppedAtSeconds ?: positionSeconds }.takeIf { it > 0 }
        val served = playing?.takeIf { episodes.linkWorks(it.url) }
        val ready = served?.let { startServed(renderer, item, ServedEpisode(it, startSeconds ?: 0.0)) }
            ?: loadItem(renderer, item, startSeconds = startSeconds)
            ?: throw IOException("The renderer didn't take ${item.media.displayName} again")
        commit(renderer, queue, ready)
    }

    fun togglePlayPause() {
        if (state.value.lostRenderer != null) return reconnect()
        val renderer = state.value.renderer ?: return
        if (state.value.stoppedAtSeconds != null) {
            operate { reload(renderer) }
            return
        }
        setPlaying(!state.value.isPlaying)
    }

    /** Pausing also works while the renderer is still loading, when it isn't playing yet. */
    fun setPlaying(isPlaying: Boolean) {
        val renderer = state.value.renderer ?: return
        operate {
            if (isPlaying) DlnaClient.play(renderer) else DlnaClient.pause(renderer)
            val now = SystemClock.elapsedRealtime()
            mutableState.update {
                it.copy(
                    transportState = if (isPlaying) "PLAYING" else "PAUSED_PLAYBACK",
                    positionSeconds = it.positionAt(now),
                    positionReadAtMs = now,
                )
            }
        }
    }

    fun seekTo(seconds: Double) {
        val renderer = state.value.renderer ?: return
        if (state.value.stoppedAtSeconds != null) {
            mutableState.update { it.copy(stoppedAtSeconds = seconds, positionSeconds = seconds) }
            return
        }
        operate {
            DlnaClient.seek(renderer, seconds)
            mutableState.update { it.copy(positionSeconds = seconds, positionReadAtMs = SystemClock.elapsedRealtime()) }
        }
    }

    fun seekBy(seconds: Int) {
        val current = state.value
        val targetMs = relativeSeekTarget(
            positionMs = (current.positionAt(SystemClock.elapsedRealtime()) * 1000).toLong(),
            offsetMs = seconds * 1000L,
            durationMs = (current.durationSeconds * 1000).toLong(),
        )
        seekTo(targetMs / 1000.0)
    }

    /** Restarts the video after its first seconds, otherwise goes back to the one before. */
    internal fun skipToPrevious() {
        val queue = state.value.queue
        val restarts = state.value.lostRenderer == null && state.value.positionSeconds > RESTART_AFTER_SECONDS
        if (restarts || !queue.hasPrevious) {
            seekTo(0.0)
        } else {
            jumpTo(queue.previous())
        }
    }

    internal fun skipToNext() {
        val queue = state.value.queue
        if (queue.next != null) jumpTo(queue.advance())
    }

    internal fun playFromQueue(id: Int) = jumpTo(state.value.queue.jumpTo(id))

    internal fun playRemoved(id: Int) = jumpTo(state.value.queue.playRemoved(id))

    internal fun removeFromQueue(id: Int) = updateQueue { it.remove(id) }

    internal fun moveInQueue(id: Int, index: Int) = updateQueue { it.move(id, index) }

    internal fun forget(id: Int) = updateQueue { it.forget(id) }

    internal fun requeue(id: Int) = updateQueue { it.requeue(id) }

    internal fun restoreToQueue(id: Int) = updateQueue { it.restore(id) }

    /** Sets the volume without waiting for the renderer, which applies changes slowly. */
    internal fun setVolume(volume: Float) {
        val renderer = state.value.renderer ?: return
        mutableState.update { it.copy(volume = volume) }
        scope.launch { runCatching { DlnaClient.setVolume(renderer, volume) } }
    }

    internal fun setMuted(muted: Boolean) {
        val renderer = state.value.renderer ?: return
        mutableState.update { it.copy(muted = muted) }
        scope.launch { runCatching { DlnaClient.setMuted(renderer, muted) } }
    }

    /** Stops the TV and ends the session, cancelling a video being sent; also how the controls disconnect. */
    fun disconnect() {
        val renderer = state.value.renderer ?: state.value.connecting
        if (renderer == null) {
            if (state.value.lostRenderer != null) endSession()
            return
        }
        // A video still resolving or opening would hold the session; its cleanup runs before the stop.
        val loading = operation
        scope.launch {
            loading?.cancelAndJoin()
            operate {
                leaveCurrent(finished = false)
                runCatching { DlnaClient.stop(renderer) }
                endSession()
            }
        }
    }

    /** Stops connecting to a renderer; a lost video keeps waiting for one. */
    internal fun cancelConnecting() {
        if (state.value.lostRenderer != null) operation?.cancel() else disconnect()
    }

    private fun jumpTo(queue: DlnaQueue) {
        if (state.value.lostRenderer != null) {
            if (state.value.busy) return
            // The renderer may still have the old video, which is no longer the one to continue.
            playing?.stop()
            playing = null
            mutableState.update {
                it.copy(queue = queue, media = queue.current?.media, positionSeconds = 0.0, durationSeconds = 0.0)
            }
            return reconnect()
        }
        val renderer = state.value.renderer ?: return
        keepServingInBackground()
        operate {
            if (!playFrom(renderer, queue)) mutableState.update { it.copy(failed = true) }
        }
    }

    /**
     * The TV streams from this process and the status polling advances the queue, so both must
     * outlive a locked screen. Started from user actions: Android refuses it from the background.
     */
    private fun keepServingInBackground() = CastProxyService.start(appContext)

    private fun updateQueue(change: (DlnaQueue) -> DlnaQueue) {
        mutableState.update { it.copy(queue = change(it.queue)) }
        dropStalePreparedNext()
    }

    /**
     * Loads the video at the queue's current index. A video that fails twice is marked failed and
     * the next one is tried; false when none played.
     */
    private suspend fun playFrom(
        renderer: DlnaRenderer,
        queue: DlnaQueue,
        finished: Boolean = false,
        retry: Boolean = false,
    ): Boolean {
        val before = state.value
        if (!retry) leaveCurrent(finished)
        rendererReplaced = false
        var target = queue
        while (true) {
            val item = target.current ?: break
            showLoading(item)
            val ready = loadItem(renderer, item, firstAttempt = if (retry && item == queue.current) 1 else 0)
            if (ready != null) {
                commit(renderer, target, ready)
                return true
            }
            target = target.markFailed(item.id)
            val following = target.advance()
            if (following.current == item) break
            target = following
        }
        if (rendererReplaced) {
            stopFailedLink(renderer, queue.copy(failedIds = target.failedIds))
            return false
        }
        mutableState.update {
            it.copy(
                queue = it.queue.copy(failedIds = target.failedIds),
                media = before.media,
                positionSeconds = before.positionSeconds,
                durationSeconds = before.durationSeconds,
                transportState = before.transportState,
            )
        }
        return false
    }

    /**
     * Every video of a jump failed after the TV was already given one of them, so the previous
     * episode is gone from it: the controls show the episode that was asked for, stopped.
     */
    private suspend fun stopFailedLink(renderer: DlnaRenderer, queue: DlnaQueue) {
        try {
            DlnaClient.stop(renderer)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
        }
        playing?.stop()
        playing = null
        mutableState.update {
            it.copy(
                queue = queue,
                media = queue.current?.media,
                positionSeconds = 0.0,
                positionReadAtMs = SystemClock.elapsedRealtime(),
                durationSeconds = 0.0,
                transportState = "STOPPED",
            )
        }
    }

    /** Shows [item] at once, so the controls don't stay on the previous video while its link is resolved. */
    private fun showLoading(item: DlnaQueueItem) = mutableState.update {
        it.copy(media = item.media, positionSeconds = 0.0, durationSeconds = 0.0, transportState = "")
    }

    /** Serves [item] and starts it on the renderer; a refused link gets one more try with another server. */
    private suspend fun loadItem(
        renderer: DlnaRenderer,
        item: DlnaQueueItem,
        firstAttempt: Int = 0,
        startSeconds: Double? = null,
    ): ServedEpisode? {
        for (attempt in firstAttempt until LINK_ATTEMPTS + firstAttempt) {
            val resolved = takePrepared(item) ?: resolveAndServe(item, attempt) ?: continue
            val ready = ServedEpisode(resolved.served, startSeconds ?: resolved.startSeconds)
            startServed(renderer, item, ready)?.let { return it }
        }
        return null
    }

    /** Starts [ready] on the renderer; null, with its servers stopped, when it doesn't play. */
    private suspend fun startServed(
        renderer: DlnaRenderer,
        item: DlnaQueueItem,
        ready: ServedEpisode,
    ): ServedEpisode? = try {
        startOnRenderer(renderer, item, ready)
        ready
    } catch (e: Exception) {
        ready.served.stop()
        if (e is CancellationException) throw e
        logcat(LogPriority.WARN, e) { "DLNA could not load a queued video" }
        null
    }

    /** Resolves the link of [item]'s episode now, since it may have expired while queued, and serves it. */
    private suspend fun resolveAndServe(item: DlnaQueueItem, attempt: Int): ServedEpisode? {
        val episodeId = item.episodeId ?: return null
        return try {
            val episode = episodes.dlnaVideo(episodeId, retry = attempt > 0) ?: return null
            ServedEpisode(videoServer.serve(episode.video, sourceOf(item)), episode.startSeconds)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.WARN, e) { "DLNA could not serve a queued video" }
            null
        }
    }

    /** The episode already announced to the renderer as the next one, when that is [item]. */
    private fun takePrepared(item: DlnaQueueItem): ServedEpisode? {
        val next = prepared?.takeIf { it.itemId == item.id } ?: return null
        prepared = null
        return ServedEpisode(next.served, next.startSeconds)
    }

    private fun sourceOf(item: DlnaQueueItem): AnimeHttpSource? =
        item.sourceId?.let { appContext.appGraph.animeSourceManager.get(it) as? AnimeHttpSource }

    private suspend fun startOnRenderer(renderer: DlnaRenderer, item: DlnaQueueItem, ready: ServedEpisode) {
        DlnaClient.load(renderer, ready.served.url, ready.served.mimeType, item.media.displayName)
        rendererReplaced = true
        DlnaStartup.awaitOpened(renderer)
        DlnaStartup.play(renderer)
        // A TV still closing the error of a dead link ignores the first Play and stays paused.
        val playing = DlnaStartup.awaitPlaying(renderer) || run {
            DlnaStartup.play(renderer)
            DlnaStartup.awaitPlaying(renderer)
        }
        // A link that died while queued only shows up as the TV never starting it.
        if (!playing) throw IOException("The renderer didn't start ${item.media.displayName}")
        resumeAt(renderer, ready.startSeconds)
    }

    /** Makes [started] the video that plays and shows [queue] from now on. */
    private fun commit(renderer: DlnaRenderer, queue: DlnaQueue, started: ServedEpisode) {
        replacePlaying(started.served)
        mutableState.update {
            it.copy(
                renderer = renderer,
                queue = queue,
                media = queue.current?.media,
                transportState = "",
                stoppedAtSeconds = null,
                lostRenderer = null,
                positionSeconds = started.startSeconds,
                positionReadAtMs = SystemClock.elapsedRealtime(),
                durationSeconds = 0.0,
            )
        }
        followStatus(renderer)
        scope.launch { refreshVolume(renderer) }
    }

    // Many renderers refuse Seek until the stream is open, so resuming is best effort.
    private suspend fun resumeAt(renderer: DlnaRenderer, seconds: Double) {
        if (seconds >= MIN_RESUME_SECONDS) runCatching { DlnaClient.seek(renderer, seconds) }
    }

    private fun replacePlaying(served: ServedVideo) {
        prepareJob?.cancel()
        if (playing !== served) playing?.stop()
        prepared?.served?.stop()
        prepared = null
        playing = served
    }

    private fun operate(action: suspend () -> Unit): Job? {
        if (state.value.busy) return null
        mutableState.update { it.copy(busy = true, failed = false, videoUnavailable = false) }
        return scope.launch {
            operation = coroutineContext[Job]
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.WARN, e) { "DLNA command failed" }
                mutableState.update { it.copy(failed = true) }
            } finally {
                mutableState.update { it.copy(busy = false, connecting = null) }
            }
        }
    }

    /** Polls the renderer: the TV's own remote or another app can also stop or replace the video. */
    private fun followStatus(renderer: DlnaRenderer) {
        statusJob?.cancel()
        statusJob = scope.launch {
            var lastAnswerAt = SystemClock.elapsedRealtime()
            var polls = 0
            while (true) {
                try {
                    if (!state.value.busy && !poll(renderer)) break
                    lastAnswerAt = SystemClock.elapsedRealtime()
                    if (++polls % VOLUME_POLL_EVERY == 0) refreshVolume(renderer)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // A renderer that stops answering was turned off or left the network.
                    if (state.value.busy) lastAnswerAt = SystemClock.elapsedRealtime()
                    if (SystemClock.elapsedRealtime() - lastAnswerAt > UNREACHABLE_TIMEOUT_MS) break
                }
                delay(STATUS_INTERVAL_MS)
            }
            onRendererLost(renderer)
        }
    }

    /** One look at the renderer. False when the session is over. */
    private suspend fun poll(renderer: DlnaRenderer): Boolean {
        val before = state.value
        val position = DlnaClient.position(renderer)
        // An operation that began meanwhile is replacing the video, so this answer describes the old one.
        if (state.value.busy) return true
        if (DlnaAutoAdvance.movedToPrepared(position.trackUri, prepared?.served?.url)) {
            startPreparedNext(renderer)
            return true
        }
        val endedAtTheEnd = DlnaAutoAdvance.endedAtTheEnd(
            position.state,
            before.positionSeconds,
            before.durationSeconds,
        )
        if (endedAtTheEnd && autoplayNext && before.queue.next != null) {
            operate { playFollowing(renderer) }
            return true
        }
        if (position.state in IDLE_STATES && keepsLostCast) {
            if (before.stoppedAtSeconds == null) holdStopped(finished = endedAtTheEnd)
            return true
        }
        if (position.state == "NO_MEDIA_PRESENT") {
            leaveCurrent(finished = endedAtTheEnd)
            return false
        }
        publish(position)
        saveProgress()
        prepareNextIfDue(renderer)
        return true
    }

    private suspend fun playFollowing(renderer: DlnaRenderer) {
        val queue = state.value.queue
        if (!playFrom(renderer, queue.advance(), finished = true)) {
            holdOrEnd(queue, finished = true)
        }
    }

    // The failures are forgotten with it: without internet every episode fails, and they work again later.
    private fun holdOrEnd(queue: DlnaQueue, finished: Boolean) {
        if (keepsLostCast) {
            mutableState.update { it.copy(queue = queue, media = queue.current?.media) }
            holdStopped(finished)
        } else {
            leaveCurrent(finished)
            endSession()
        }
    }

    /** The TV stopped the video: it stays, so Play can bring it back where it was. */
    private fun holdStopped(finished: Boolean) {
        leaveCurrent(finished)
        mutableState.update {
            val position = if (finished) 0.0 else it.positionSeconds
            it.copy(transportState = "STOPPED", stoppedAtSeconds = position, positionSeconds = position)
        }
    }

    /** The renderer was turned off or left the network, so its video and queue wait for it. */
    private fun onRendererLost(renderer: DlnaRenderer) {
        if (!keepsLostCast || state.value.media == null) return endSession()
        prepareJob?.cancel()
        prepared?.served?.stop()
        prepared = null
        setNextUnsupported = false
        leaveCurrent(finished = false)
        mutableState.update {
            it.copy(
                renderer = null,
                lostRenderer = renderer,
                transportState = "",
                stoppedAtSeconds = null,
                failed = false,
            )
        }
    }

    private fun publish(position: DlnaClient.Position) = mutableState.update {
        it.copy(
            transportState = position.state,
            stoppedAtSeconds = null,
            positionSeconds = position.positionSeconds ?: it.positionSeconds,
            positionReadAtMs = SystemClock.elapsedRealtime(),
            durationSeconds = position.durationSeconds ?: it.durationSeconds,
        )
    }

    private fun saveProgress() {
        val current = state.value
        val item = current.queue.current ?: return
        if (current.isPlaying) progress.onPosition(item, current.positionSeconds, current.durationSeconds)
    }

    private fun leaveCurrent(finished: Boolean) {
        val current = state.value
        val item = current.queue.current ?: return
        progress.onLeft(item, current.positionSeconds, current.durationSeconds, finished)
    }

    private fun prepareNextIfDue(renderer: DlnaRenderer) {
        val current = state.value
        val due = autoplayNext && !setNextUnsupported && prepareJob?.isActive != true &&
            current.queue.next != null && current.isPlaying && needsPreparing(current)
        if (due) prepareJob = scope.launch { prepareNext(renderer) }
    }

    private fun needsPreparing(current: State): Boolean =
        prepared == null &&
            DlnaAutoAdvance.isNearEnd(current.positionAt(SystemClock.elapsedRealtime()), current.durationSeconds)

    /**
     * Resolves the next episode's link and announces it to the renderer. A link that can't be
     * resolved marks the episode failed, so the one after it is prepared instead; a renderer
     * refusing SetNextAVTransportURI is left to the fallback of loading the next episode after the
     * stop.
     */
    private suspend fun prepareNext(renderer: DlnaRenderer) {
        val item = state.value.queue.next ?: return
        val ready = resolveAndServe(item, attempt = 0) ?: resolveAndServe(item, attempt = 1)
        if (ready == null) {
            mutableState.update { it.copy(queue = it.queue.markFailed(item.id)) }
            return
        }
        try {
            DlnaClient.setNext(renderer, ready.served.url, ready.served.mimeType, item.media.displayName)
            logcat(LogPriority.INFO) { "DLNA next episode announced" }
        } catch (e: Exception) {
            ready.served.stop()
            if (e is CancellationException) throw e
            setNextUnsupported = true
            val code =
                (e as? DlnaSoapException)?.let { "HTTP ${it.httpCode}, UPnP error ${it.errorCode}" }
                    ?: e.javaClass.simpleName
            logcat(LogPriority.INFO) { "DLNA next episode announcement failed: $code" }
            return
        }
        if (state.value.queue.next?.id != item.id) {
            ready.served.stop()
            runCatching { DlnaClient.clearNext(renderer) }
            return
        }
        prepared = PreparedNext(item.id, ready.served, ready.startSeconds)
    }

    private fun dropStalePreparedNext() {
        val renderer = state.value.renderer ?: return
        val stale = prepared?.takeIf { it.itemId != state.value.queue.next?.id } ?: return
        prepared = null
        stale.served.stop()
        scope.launch { runCatching { DlnaClient.clearNext(renderer) } }
    }

    /** The renderer moved on to the prepared episode by itself: the finished one's servers can go. */
    private fun startPreparedNext(renderer: DlnaRenderer) {
        val next = prepared ?: return
        val left = state.value
        leaveCurrent(finished = DlnaAutoAdvance.isAtTheEnd(left.positionSeconds, left.durationSeconds))
        playing?.stop()
        playing = next.served
        prepared = null
        mutableState.update {
            val queue = it.queue.jumpTo(next.itemId)
            it.copy(
                queue = queue,
                media = queue.current?.media,
                positionSeconds = 0.0,
                positionReadAtMs = SystemClock.elapsedRealtime(),
                durationSeconds = 0.0,
            )
        }
        operate { followPreparedStart(renderer, next.startSeconds) }
    }

    /**
     * The announced link can expire before the TV opens it (MEGA links last about a minute), and
     * the TV then stops with an error. The episode is loaded again with a fresh link.
     */
    private suspend fun followPreparedStart(renderer: DlnaRenderer, startSeconds: Double) {
        if (DlnaStartup.awaitPlaying(renderer)) {
            resumeAt(renderer, startSeconds)
            return
        }
        logcat(LogPriority.INFO) { "DLNA announced episode didn't start, loading it again" }
        val queue = state.value.queue
        if (!playFrom(renderer, queue, retry = true)) holdOrEnd(queue, finished = false)
    }

    private suspend fun refreshVolume(renderer: DlnaRenderer) {
        if (renderer.volumeControl == null) return
        val volume = runCatching { DlnaClient.volume(renderer) }.getOrNull() ?: return
        val muted = runCatching { DlnaClient.isMuted(renderer) }.getOrNull() ?: false
        mutableState.update { it.copy(volume = volume, muted = muted) }
    }

    private fun endSession() {
        statusJob?.cancel()
        statusJob = null
        prepareJob?.cancel()
        mutableState.update { State(busy = it.busy) }
        setNextUnsupported = false
        releaseMedia()
    }

    private fun releaseMedia() {
        playing?.stop()
        playing = null
        prepared?.served?.stop()
        prepared = null
    }

    private companion object {
        const val STATUS_INTERVAL_MS = 1_500L
        const val VOLUME_POLL_EVERY = 4
        const val MIN_RESUME_SECONDS = 5.0
        const val RESTART_AFTER_SECONDS = 10.0
        const val UNREACHABLE_TIMEOUT_MS = 15_000L
        const val LINK_ATTEMPTS = 2
        private val ACTIVE_STATES = setOf("PLAYING", "PAUSED_PLAYBACK", "TRANSITIONING")
        private val IDLE_STATES = setOf("STOPPED", "NO_MEDIA_PRESENT")
    }
}
