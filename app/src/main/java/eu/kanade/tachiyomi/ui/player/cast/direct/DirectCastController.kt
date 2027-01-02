package eu.kanade.tachiyomi.ui.player.cast.direct

import android.content.Context
import com.google.android.gms.cast.framework.CastContext
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.ui.player.cast.CastAutoplay
import eu.kanade.tachiyomi.ui.player.cast.CastPlaybackSpeed
import eu.kanade.tachiyomi.ui.player.cast.CastProgressSync
import eu.kanade.tachiyomi.ui.player.cast.CastProxyService
import eu.kanade.tachiyomi.ui.player.cast.CastTriedServers
import eu.kanade.tachiyomi.ui.player.cast.CastVideoUrl
import eu.kanade.tachiyomi.ui.player.cast.EpisodeCastSender
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.util.LocalHttpServerService
import eu.kanade.tachiyomi.util.system.isOnline
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * Owns the direct (Play-services-free) cast session for the whole app, so casting survives leaving
 * the player, like a Google Cast session does. It also keeps the session's [queue] and plays the
 * next video when one ends.
 */
@Inject
@SingleIn(AppScope::class)
class DirectCastController(
    context: Context,
    private val playerPreferences: PlayerPreferences,
) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val discovery = CastDeviceDiscovery(appContext)

    val devices: StateFlow<List<DirectCastDevice>> = discovery.devices
    val isScanning: StateFlow<Boolean> = discovery.isScanning

    private val _session = MutableStateFlow<DirectCastSession?>(null)
    val session: StateFlow<DirectCastSession?> = _session.asStateFlow()

    private val _device = MutableStateFlow<DirectCastDevice?>(null)

    /** Increments with every [connect]; only the latest attempt may change [device] or [session]. */
    private val connectAttempt = AtomicInteger()
    private val connecting = AtomicReference<Deferred<DirectCastSession>?>()

    /** The device of the current or connecting session. */
    val device: StateFlow<DirectCastDevice?> = _device.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<DirectCastState?> = _session
        .flatMapLatest { it?.state ?: flowOf(null) }
        .stateIn(scope, SharingStarted.Eagerly, null)

    private val _queue = MutableStateFlow(DirectCastQueue())
    val queue: StateFlow<DirectCastQueue> = _queue.asStateFlow()

    private val _episodeEnded = MutableSharedFlow<Long>(extraBufferCapacity = 1)

    /**
     * A library episode the receiver played to its end with nothing queued after it. The queue goes
     * on by itself; what follows its last episode is up to [CastAutoplay].
     */
    val episodeEnded: SharedFlow<Long> = _episodeEnded.asSharedFlow()

    private val nextItemId = AtomicInteger()

    private val episodeSender by lazy { EpisodeCastSender(appContext) }

    private val _stoppedAtSeconds = MutableStateFlow<Double?>(null)

    /** Where Stop left the current video, while it stays stopped: a stopped receiver has nothing to resume. */
    val stoppedAtSeconds: StateFlow<Double?> = _stoppedAtSeconds.asStateFlow()

    /**
     * The ended media the queue already handled. Statuses repeat while the receiver sits idle, and
     * handling one twice skipped a video or dropped the one loaded after it.
     */
    private val endTracker = DirectCastEndTracker()
    private val progress = DirectCastProgress()

    private val _interrupted = MutableStateFlow<InterruptedCast?>(null)

    /** The session that was lost, until the user reconnects, plays something else or gives it up. */
    val interrupted: StateFlow<InterruptedCast?> = _interrupted.asStateFlow()

    /** Whether the current connection is made to continue the interrupted video, which loads right after it. */
    @Volatile
    var isResuming = false
        private set

    private val loadAttempt = AtomicInteger()

    @Volatile
    private var isSending = false

    private val _isRetrying = MutableStateFlow(false)

    /** Whether the receiver couldn't play the current video and it's being sent again. */
    val isRetrying: StateFlow<Boolean> = _isRetrying.asStateFlow()

    init {
        state.onEach { state ->
            val media = state?.media ?: return@onEach
            progress.onStatus(media)
            // The answer to the load tells the same failure.
            if (state.failed && isSending) return@onEach
            val ended = state.isFinished || state.failed || state.wasCancelled
            if (!endTracker.isEnd(media.contentId, ended, state.failed)) return@onEach
            when {
                // Whoever stopped it, the video stays so Play can bring it back.
                state.wasCancelled -> holdAsStopped()

                state.failed -> _queue.value.current?.let(::recoverFromFailure)

                else -> {
                    progress.onFinished()
                    val queue = _queue.value
                    if (queue.next == null) queue.current?.episodeId?.let(_episodeEnded::tryEmit)
                    playNextQueued()
                }
            }
        }.launchIn(scope)
    }

    // An online episode often fails only because its link expired while it waited in the queue,
    // so it goes again with a fresh link, then from other servers. Like Google Cast's queue, a video that still can't
    // play is skipped instead of stalling the queue.
    private fun recoverFromFailure(item: DirectCastItem) = scope.launch {
        try {
            if (!recover(item)) appContext.toast(TLMR.strings.cast_error_loading)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.WARN, e) { "Direct cast: couldn't send the episode again" }
            appContext.toast(TLMR.strings.cast_error_loading)
        }
    }

    /** @return false when [item] can't be played and the queue moved on. */
    private suspend fun recover(item: DirectCastItem): Boolean {
        _queue.update { it.playing(item) }
        // Without internet every queued episode would fail in turn, so the current one waits for the user.
        if (!item.servedLocally && !appContext.isOnline()) {
            holdAsStopped()
            appContext.toast(MR.strings.exception_offline)
            return true
        }
        _isRetrying.value = true
        val sent = try {
            sendAgain(item)
        } finally {
            _isRetrying.value = false
        }
        if (sent) return true
        // Picked again later, it starts over from the preferred server.
        item.episodeId?.let(CastTriedServers::forget)
        _queue.update { it.markFailed(item.id) }
        playNextQueued()
        return false
    }

    private suspend fun sendAgain(item: DirectCastItem): Boolean {
        val episodeId = item.episodeId ?: return false
        if (item.servedLocally || !playerPreferences.castRetryOtherServer().get()) return false
        var failed = item
        while (true) {
            val attempt = loadAttempt.get()
            val retried = retriedItem(episodeId, failed)
            // Finding a link takes seconds, in which the user may have picked something else or left.
            if (attempt != loadAttempt.get() || _session.value == null) throw CancellationException("Nothing to retry")
            retried ?: return false
            _queue.update { it.replace(retried) }
            try {
                load(retried, retriesRefusal = false)
                return true
            } catch (e: CastVideoRefusedException) {
                logcat(LogPriority.WARN, e) { "Direct cast: the episode was refused again" }
                failed = retried
            }
        }
    }

    private suspend fun retriedItem(episodeId: Long, failed: DirectCastItem): DirectCastItem? = try {
        episodeSender.retryRequest(episodeId, failed.contentId)
            ?.let { DirectCastItem.fromLoadRequest(failed.id, it.toJson().toString()) }
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        logcat(LogPriority.WARN, e) { "Direct cast: couldn't find another video for the episode" }
        null
    }

    private fun holdAsStopped() {
        if (_stoppedAtSeconds.value == null) _stoppedAtSeconds.value = progress.positionSeconds
    }

    private fun playNextQueued() {
        val next = _queue.value.next ?: return
        if (playerPreferences.castQueueAutoplay().get()) playQueued(next)
    }

    /** Loads the current video again, after it finished or failed. */
    suspend fun replayCurrent() {
        val item = _queue.value.current ?: return
        if (state.value?.isFinished == true) load(item, startSeconds = 0.0) else loadWhereLeft(item)
    }

    fun startDiscovery() = discovery.start(scope)

    fun stopDiscovery() = discovery.stop()

    suspend fun addDeviceByIp(host: String): DirectCastDevice? = discovery.addManual(host.trim())

    /**
     * Connects to [device], replacing any current session. The queue of an interrupted one stays, with
     * its video stopped where it was. Throws when the receiver cannot be reached.
     */
    suspend fun connect(device: DirectCastDevice): DirectCastSession {
        isResuming = false
        return openConnection(device).also { settleInterrupted() }
    }

    /**
     * Connects to [device] and continues the interrupted video where it was, unless the receiver kept
     * playing it. Throws when the receiver cannot be reached; the video and the queue stay either way.
     */
    suspend fun resumeOn(device: DirectCastDevice) {
        val interrupted = _interrupted.value ?: return
        val item = _queue.value.current ?: return
        isResuming = true
        val session = openConnection(device)
        if (session.state.value.media.isStillOn(item)) {
            isResuming = false
            _interrupted.value = null
        } else {
            playQueued(item, interrupted.positionSeconds)
        }
    }

    // One that finished meanwhile is still the receiver's last video; the queue moves on from its status.
    private fun CastV2Protocol.MediaStatus?.isStillOn(item: DirectCastItem): Boolean {
        if (this == null || contentId == null || contentId != item.contentId) return false
        return playerState != CastV2Protocol.PlayerState.IDLE || idleReason == "FINISHED"
    }

    /** [resumeOn] the device that was lost, telling the user when it can't be reached. */
    fun reconnect() {
        val lost = _interrupted.value?.device ?: return
        if (_device.value != null) return
        // Its address may have changed since.
        val device = devices.value.firstOrNull { it.id == lost.id } ?: lost
        scope.launch {
            try {
                resumeOn(device)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logcat(LogPriority.WARN, e) { "Direct cast: couldn't reconnect to ${device.name}" }
                appContext.toast(TLMR.strings.cast_connection_error)
            }
        }
    }

    /** Turns the interrupted video into a stopped one, now that a receiver is there to play it. */
    private fun settleInterrupted() {
        val interrupted = _interrupted.value ?: return
        if (_session.value == null) return
        _stoppedAtSeconds.value = interrupted.positionSeconds
        _interrupted.value = null
    }

    private suspend fun openConnection(device: DirectCastDevice): DirectCastSession {
        val attempt = connectAttempt.incrementAndGet()
        val replaced = _session.value
        _session.value = null
        _device.value = device
        if (_interrupted.value == null) {
            _queue.value = DirectCastQueue()
            _stoppedAtSeconds.value = null
        }
        return try {
            replaced?.disconnect("Switched device")
            openSession(device).also { session ->
                if (attempt != connectAttempt.get()) {
                    // A newer connect started while this one was finishing.
                    session.disconnect("Switched device")
                    throw CancellationException("Superseded by another connect")
                }
                _session.value = session
                discovery.stop()
                // CastSessionService keeps the app awake for this session, with its own notification.
                CastProxyService.stop(appContext)
                scope.launch {
                    val ended = session.awaitEnd()
                    logcat(LogPriority.INFO) { "Direct cast session ended: ${ended.endReason}" }
                    if (_session.value === session) onSessionLost()
                }
            }
        } catch (e: Throwable) {
            // A failed or cancelled attempt must not clear the device of the attempt that replaced it.
            if (attempt == connectAttempt.get()) _device.value = null
            throw e
        }
    }

    /** Opens the connection in a job of its own, so [endSession] can cut it without waiting for the receiver. */
    private suspend fun openSession(device: DirectCastDevice): DirectCastSession = coroutineScope {
        val connection = async { DirectCastSession.connect(device.host, device.port) }
        connecting.getAndSet(connection)?.cancel()
        try {
            connection.await()
        } finally {
            connecting.compareAndSet(connection, null)
        }
    }

    /** Plays [loadRequest] now; what was queued still follows it. Throws when the receiver refuses it. */
    suspend fun play(
        loadRequest: String,
    ) = load(DirectCastItem.fromLoadRequest(nextItemId.incrementAndGet(), loadRequest))

    /**
     * Queues [loadRequest] after the last video, or plays it right away when the receiver has
     * nothing to play and nothing is waiting.
     *
     * @return whether it plays now.
     */
    suspend fun enqueue(loadRequest: String): Boolean {
        val media = state.value?.media
        val receiverFree = media == null || media.playerState == CastV2Protocol.PlayerState.IDLE
        // The receiver reports IDLE while it loads a video, so the current one counts until its end
        // arrives; otherwise the next episode of a batch would replace it.
        val videoWaiting = _stoppedAtSeconds.value != null ||
            (_queue.value.current != null && (media == null || endTracker.isLoadedVideoActive))
        if (receiverFree && !videoWaiting && _queue.value.upcoming.isEmpty()) {
            play(loadRequest)
            return true
        }
        val item = DirectCastItem.fromLoadRequest(nextItemId.incrementAndGet(), loadRequest)
        _queue.update { it.enqueue(item.checkedBeforePlaying()) }
        return false
    }

    suspend fun skipToNext() {
        _queue.value.next?.let { loadWhereLeft(it) }
    }

    /** Goes back to the video played before, or to the start of this one when it is the first. */
    suspend fun skipToPrevious() {
        val previous = _queue.value.previous
        if (previous != null) loadWhereLeft(previous) else _session.value?.seek(0.0)
    }

    suspend fun jumpTo(itemId: Int) {
        _queue.value.items.firstOrNull { it.id == itemId }?.let { loadWhereLeft(it) }
    }

    fun removeFromQueue(itemId: Int) = _queue.update { it.remove(itemId) }

    fun moveInQueue(itemId: Int, index: Int) = _queue.update { it.move(itemId, index) }

    /** Puts a played video at the end of the queue. */
    fun requeue(itemId: Int) = _queue.update { it.move(itemId, it.items.size) }

    fun restoreToQueue(itemId: Int) = _queue.update { it.restore(itemId) }

    fun forget(itemId: Int) = _queue.update { it.forget(itemId) }

    /** Plays a removed video now; it goes back into the queue right after the current one. */
    suspend fun playRemoved(itemId: Int) {
        val (queue, item) = _queue.value.takeRemoved(itemId)
        item ?: return
        _queue.value = queue
        loadWhereLeft(item)
    }

    /** Sets the speed of what plays now; see [CastPlaybackSpeed] for when it starts over. */
    suspend fun setPlaybackSpeed(speed: Float) {
        playerPreferences.castPlaybackSpeed().set(speed)
        if (state.value?.media != null) _session.value?.setPlaybackRate(speed.toDouble())
    }

    // The request keeps where the episode was when it was queued, and it may have played since.
    private suspend fun loadWhereLeft(item: DirectCastItem) {
        CastProgressSync.saveBeforeLeaving(appContext)
        load(item, savedStartSeconds(item))
    }

    private suspend fun savedStartSeconds(item: DirectCastItem): Double? =
        item.episodeId?.let { episodeSender.savedPositionMs(it) }?.let { it / 1000.0 }

    // A queued video loads at the speed chosen now, not the one it was queued with. Picking one while
    // the device is lost connects to it again first.
    private suspend fun load(queued: DirectCastItem, startSeconds: Double? = null, retriesRefusal: Boolean = true) {
        val attempt = loadAttempt.incrementAndGet()
        try {
            val session = _session.value ?: openLostDevice()
            val item = withWorkingLink(queued)
            if (attempt != loadAttempt.get()) throw CancellationException("Superseded by another load")
            try {
                loadOn(session, item, startSeconds)
            } catch (e: IOException) {
                if (attempt != loadAttempt.get()) throw CancellationException("Superseded by another load")
                if (e !is CastVideoRefusedException || !retriesRefusal || !recover(item)) throw e
            }
            _interrupted.value = null
        } catch (e: Throwable) {
            if (attempt == loadAttempt.get()) settleInterrupted()
            throw e
        } finally {
            if (attempt == loadAttempt.get()) isResuming = false
        }
    }

    private suspend fun openLostDevice(): DirectCastSession {
        val lost = _interrupted.value ?: throw IllegalStateException("No direct cast session")
        isResuming = true
        return openConnection(lost.device)
    }

    private suspend fun withWorkingLink(item: DirectCastItem): DirectCastItem {
        val episodeId = item.episodeId
        if (!item.linkUnchecked || episodeId == null) return item
        if (item.contentId != null && episodeSender.linkWorks(item.contentId)) return item
        return try {
            val request = episodeSender.freshRequest(episodeId) ?: return item
            DirectCastItem.fromLoadRequest(item.id, request.toJson().toString())
                .also { fresh -> _queue.update { it.replace(fresh) } }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.WARN, e) { "Direct cast: couldn't get a new link for the episode" }
            item
        }
    }

    private suspend fun loadOn(session: DirectCastSession, item: DirectCastItem, startSeconds: Double?) {
        if (item.servedLocally) LocalHttpServerService.start(appContext)
        endTracker.onLoad(item.contentId)
        progress.onLoad(item.contentId, startSeconds ?: item.startSeconds)
        if (!_queue.value.isCurrentEpisode(item)) CastPlaybackSpeed(playerPreferences).startOver()
        isSending = true
        try {
            session.load(item.loadRequest, playerPreferences.castPlaybackSpeed().get().toDouble(), startSeconds)
            // Some receivers accept a video and report right away that it can't be played.
            val answered = session.state.value
            if (answered.failed && endTracker.isEnd(answered.media?.contentId, ended = true, failed = true)) {
                throw CastVideoRefusedException()
            }
        } catch (e: Throwable) {
            endTracker.onLoadFailed()
            throw e
        } finally {
            isSending = false
        }
        _stoppedAtSeconds.value = null
        _queue.update { it.playing(item).replace(item.checkedBeforePlaying()) }
    }

    // Links expire while an episode waits its turn, or before the user goes back to it.
    private fun DirectCastItem.checkedBeforePlaying(): DirectCastItem =
        copy(linkUnchecked = playerPreferences.castRetryOtherServer().get())

    private fun playQueued(item: DirectCastItem, startSeconds: Double? = null) = scope.launch {
        try {
            load(item, startSeconds ?: savedStartSeconds(item))
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.ERROR, e) { "Direct cast: couldn't play the next queued video" }
            appContext.toast(TLMR.strings.cast_error_loading)
        }
    }

    /** Stops the current video and keeps the connection and the queue; [resumeStopped] brings it back. */
    suspend fun stopVideo() {
        val session = _session.value ?: return
        if (_queue.value.current != null) {
            _stoppedAtSeconds.value = state.value?.estimatedPositionSeconds(System.currentTimeMillis()) ?: 0.0
        }
        session.stopMedia()
    }

    /** Loads the stopped video again where it was; if it can't, it stays stopped. */
    suspend fun resumeStopped() {
        val item = _queue.value.current ?: return
        load(item, _stoppedAtSeconds.value ?: return)
    }

    private fun onSessionLost() {
        val device = _device.value
        if (device == null || _queue.value.current == null || !playerPreferences.castKeepQueueOnDrop().get()) {
            return forgetSession()
        }
        val position = _interrupted.value?.positionSeconds ?: _stoppedAtSeconds.value ?: progress.positionSeconds
        _interrupted.value = InterruptedCast(device, position, progress.durationSeconds)
        _queue.update { it.withLinksUnchecked() }
        _stoppedAtSeconds.value = null
        // The proxy stays until CastProxyService finds it idle: after a network cut the TV may still play from it.
        _session.value = null
        _device.value = null
    }

    private fun forgetSession() {
        _interrupted.value = null
        isResuming = false
        _session.value = null
        _device.value = null
        _queue.value = DirectCastQueue()
        _stoppedAtSeconds.value = null
        // The LAN servers started for this receiver are not needed any more.
        val googleActive = runCatching {
            CastContext.getSharedInstance(appContext).sessionManager.currentCastSession?.let {
                it.isConnected || it.isConnecting
            } == true
        }.getOrDefault(false)
        if (!googleActive) CastVideoUrl.stop(appContext)
    }

    /**
     * Forgets the session at once, or the connection being made, or the lost one, and closes the receiver's
     * app in the background: a slow receiver must not keep this backend in use.
     */
    fun endSession() {
        val session = _session.value
        if (session == null && _device.value == null && _interrupted.value == null) return
        loadAttempt.incrementAndGet()
        connectAttempt.incrementAndGet()
        connecting.getAndSet(null)?.cancel()
        forgetSession()
        if (session != null) scope.launch { session.stop() }
    }
}
