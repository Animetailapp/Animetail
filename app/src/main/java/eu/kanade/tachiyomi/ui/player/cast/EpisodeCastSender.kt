package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import android.content.Intent
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaLoadRequestData
import com.google.android.gms.cast.MediaQueueData
import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastActivity
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaEpisodeVideo
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaMedia
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaQueueItem
import eu.kanade.tachiyomi.ui.player.cast.dlna.openDlnaControls
import eu.kanade.tachiyomi.ui.player.loader.EpisodeLoader
import eu.kanade.tachiyomi.ui.player.loader.HosterLoader
import eu.kanade.tachiyomi.ui.player.utils.resumePositionMs
import eu.kanade.tachiyomi.util.LocalHttpServer
import eu.kanade.tachiyomi.util.LocalHttpServerService
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import logcat.LogPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.i18n.tail.TLMR
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Sends episodes to the cast device from outside the player, through whichever backend is in use.
 *
 * @param context an activity context: Google Cast shows its device picker when nothing is connected.
 * @param opensControls false for episodes the user didn't send, as they may be doing something else. They only go to a
 * device that is already connected.
 */
class EpisodeCastSender(private val context: Context, private val opensControls: Boolean = true) {

    private val graph get() = context.appGraph
    private val codecProbe by lazy { CastCodecProbe(graph.networkHelper.client) }
    private val episodeInfoReader by lazy { CastEpisodeInfoReader(context) }
    private val skipsAv1 get() = graph.playerPreferences.castSkipAv1Videos().get()
    private val checksLinks get() = graph.playerPreferences.castRetryOtherServer().get()

    /**
     * Plays [episode] on the device, or queues it after what plays there with
     * [CastSendMode.ADD_TO_QUEUE]. Without [video], the one the player would pick is resolved.
     * Waits for the device's answer, so episodes sent one after another keep their order.
     *
     * @param quiet leaves the success and failure messages to the caller, as when sending several.
     * @param stillWanted asked once the video is found, which can take a while; false drops it.
     * @return whether the device took the episode.
     */
    suspend fun send(
        anime: Anime,
        episode: Episode,
        mode: CastSendMode,
        video: Video? = null,
        quiet: Boolean = false,
        stillWanted: () -> Boolean = { true },
    ): Boolean {
        CastTriedServers.forget(episode.id)
        video?.let { CastTriedServers.add(episode.id, CastTriedServers.serverOf(it)) }
        // Same order as the controls shown (rememberConnectedCast): a direct session wins over DLNA.
        val dlnaConnected = graph.dlnaPlayback.state.value.renderer != null
        if (dlnaConnected && graph.directCastController.session.value == null) {
            return sendToDlna(anime, episode, video, mode, quiet)
        }
        val livePositionMs = withUIContext { CastProgressSync.livePositionMs(context, episode.id) }
        val keepsPlaying = mode != CastSendMode.ADD_TO_QUEUE && video == null &&
            continuesOnDevice(livePositionMs, openControls = opensControls && !quiet)
        if (keepsPlaying) return true
        val castVideo = video ?: withIOContext { bestVideo(anime, episode) }
        if (castVideo == null) {
            if (!quiet) context.toast(TLMR.strings.cast_episode_no_video)
            return false
        }
        if (skipsAv1 && codecProbe.isAv1(castVideo)) context.toast(TLMR.strings.cast_av1_warning)
        val mediaInfo = CastMediaBuilder(context).buildMediaInfo(castVideo, castEpisodeInfo(anime, episode))
        val startMs = livePositionMs ?: startPositionMs(episode)
        if (!withUIContext { stillWanted() }) return false
        if (usesDirectCast(context)) return withUIContext { sendToDirectCast(mediaInfo, startMs, mode, quiet) }
        val session = withUIContext { if (opensControls) awaitSession() else connectedSession() } ?: return false
        return sendToGoogleCastWithRetries(session, episode.id, loadRequest(mediaInfo, startMs), mode, quiet)
    }

    internal suspend fun enqueueDownloads(downloads: List<DownloadedCastEpisode>): Int {
        if (downloads.isEmpty()) return 0
        val direct = usesDirectCast(context)
        if (direct && graph.directCastController.session.value == null) {
            context.toast(TLMR.strings.cast_not_connected)
            return 0
        }
        val client = if (direct) null else withUIContext { awaitSession()?.remoteMediaClient }
        if (!direct && client == null) return 0

        val mediaBuilder = CastMediaBuilder(context)
        val firstAnime = downloads.first().anime
        val queueTitle = if (downloads.all { it.anime.id == firstAnime.id }) {
            episodeInfoReader.current(firstAnime).title
        } else {
            context.stringResource(TLMR.strings.downloads_library_title)
        }
        var queued = 0
        var castQueueLoaded = false
        for (batch in downloads.chunked(30)) {
            val items = batch.mapNotNull { (anime, episode, video) ->
                try {
                    CastTriedServers.forget(episode.id)
                    CastTriedServers.add(episode.id, CastTriedServers.serverOf(video))
                    val media = mediaBuilder.buildMediaInfo(video, castEpisodeInfo(anime, episode))
                    MediaQueueItem.Builder(media)
                        .setAutoplay(true)
                        .setStartTime(startPositionMs(episode) / 1000.0)
                        .build()
                } catch (error: Exception) {
                    if (error is CancellationException) throw error
                    logcat(LogPriority.ERROR, error) { "Cast: couldn't prepare download for episode ${episode.id}" }
                    null
                }
            }
            if (items.isEmpty()) continue

            if (direct) {
                for (item in items) {
                    val media = item.media ?: continue
                    val sent = withUIContext {
                        sendToDirectCast(
                            media,
                            (item.startTime * 1000).toLong(),
                            CastSendMode.ADD_TO_QUEUE,
                            quiet = true,
                        )
                    }
                    if (!sent) return queued
                    queued++
                }
            } else if (client != null) {
                val sent =
                    withUIContext {
                        enqueueGoogleDownloads(client, queueTitle, items, castQueueLoaded)
                    }
                if (!sent) return queued
                castQueueLoaded = true
                queued += items.size
            }
        }
        return queued
    }

    private suspend fun enqueueGoogleDownloads(
        client: RemoteMediaClient,
        title: String,
        items: List<MediaQueueItem>,
        alreadyLoaded: Boolean,
    ): Boolean {
        val playerState = client.mediaStatus?.playerState
        val append = alreadyLoaded || (playerState != null && playerState != MediaStatus.PLAYER_STATE_IDLE) ||
            client.mediaQueue.itemCount > 0
        val result = if (append) {
            client.queueInsertItems(items.toTypedArray(), MediaQueueItem.INVALID_ITEM_ID, null).awaitResult()
        } else {
            val queue = MediaQueueData.Builder()
                .setName(title)
                .setItems(items)
                .setStartIndex(0)
                .setStartTime((items.first().startTime * 1000).toLong())
                .build()
            val request = MediaLoadRequestData.Builder()
                .setQueueData(queue)
                .setAutoplay(true)
                .setPlaybackRate(CastPlaybackSpeed(graph.playerPreferences).forLoad(client, items.first().media))
                .build()
            client.load(request).awaitResult()
        }
        if (result.status.isSuccess && !append) {
            GoogleCastStoppedQueue.clear()
            context.startActivity(Intent(context, ExpandedControlsActivity::class.java))
        }
        if (!result.status.isSuccess) logcat(LogPriority.ERROR) { "Cast: couldn't queue downloads: ${result.status}" }
        return result.status.isSuccess
    }

    // The device may still refuse a link that passed the check; it then gets the same retries as
    // a queued episode that fails. Direct cast's controller retries on its own.
    private suspend fun sendToGoogleCastWithRetries(
        session: CastSession,
        episodeId: Long,
        firstRequest: MediaLoadRequestData,
        mode: CastSendMode,
        quiet: Boolean,
    ): Boolean {
        val retries = graph.playerPreferences.castRetryOtherServer().get()
        var request = firstRequest
        while (true) {
            val mediaInfo = request.mediaInfo ?: return false
            val sent = withUIContext {
                sendToGoogleCast(session, mediaInfo, request.currentTime, mode, quiet, reportFailure = !retries)
            }
            if (sent || !retries) return sent
            request = retryRequest(episodeId, mediaInfo.contentId) ?: break
        }
        if (!quiet) context.toast(TLMR.strings.cast_error_loading)
        return false
    }

    /**
     * [episodeId] again after the device couldn't play it: hosters like MEGA hand out links that
     * answer 403 by the time a queued episode plays. The first retry asks the same server for a
     * fresh link; the next [MAX_OTHER_SERVERS] go to servers the episode wasn't sent from yet.
     * Null once those ran out or no video was found.
     *
     * @param failedUrl the URL the device couldn't play, to tell whether the same server is worth another try.
     */
    suspend fun retryRequest(episodeId: Long, failedUrl: String? = null): MediaLoadRequestData? {
        failedUrl?.let { onVideoFailed(episodeId, it) }
        val retry = nextRetry(episodeId) ?: return null
        val mediaInfo = CastMediaBuilder(
            context,
        ).buildMediaInfo(retry.video, castEpisodeInfo(retry.anime, retry.episode))
        return loadRequest(mediaInfo, startPositionMs(retry.episode))
    }

    private suspend fun onVideoFailed(episodeId: Long, url: String) {
        when {
            codecProbe.isAv1(url) -> CastTriedServers.refuseAv1(episodeId)

            // The same server may hand out the same URL again, and what was stored of it may be damaged.
            !CastTriedServers.wasRetried(episodeId) -> withIOContext { CastVideoUrl.dropCached(url) }
        }
    }

    /**
     * Whether [url], a video already sent to a device, can still be played from it. A downloaded episode
     * comes from the phone's local server, which may have stopped meanwhile and is started again.
     */
    suspend fun linkWorks(url: String): Boolean {
        if (LocalHttpServer.isFileUrl(url)) {
            LocalHttpServerService.start(context)
            withTimeoutOrNull(LOCAL_SERVER_START) { LocalHttpServerService.running.first { it } }
        }
        return codecProbe.serves(url)
    }

    /**
     * [episodeId] again once the URL it was sent with stopped working, from the server it was last sent
     * from when it still has it. That server's link is only asked for again if the known one expired.
     * Null when no video was found.
     */
    suspend fun freshRequest(episodeId: Long): MediaLoadRequestData? {
        val episode = graph.getEpisode.await(episodeId) ?: return null
        val anime = graph.getAnime.await(episode.animeId) ?: return null
        val server = CastTriedServers.lastOf(episodeId)
        CastTriedServers.forget(episodeId)
        val known = withIOContext { bestVideo(anime, episode, preferred = server) }
        val fromSameServer = server == null || CastTriedServers.lastOf(episodeId) == server
        val video = if (known != null && fromSameServer && codecProbe.probe(known) != CastVideoProbe.BROKEN) {
            known
        } else {
            CastTriedServers.forget(episodeId)
            dropCachedLinks(anime, episode)
            withIOContext { bestVideo(anime, episode, preferred = server) }
        } ?: return null
        val mediaInfo = CastMediaBuilder(context).buildMediaInfo(video, castEpisodeInfo(anime, episode))
        return loadRequest(mediaInfo, startPositionMs(episode))
    }

    /**
     * The video of [episodeId] for a DLNA renderer, resolved now because links expire. With [retry]
     * it follows the same rule as [retryRequest]: a fresh link first, then other servers.
     * Null when the episode has no video left to try.
     */
    internal suspend fun dlnaVideo(episodeId: Long, retry: Boolean): DlnaEpisodeVideo? {
        if (retry) return nextRetry(episodeId)?.let { DlnaEpisodeVideo(it.video, startPositionMs(it.episode) / 1000.0) }
        CastTriedServers.forget(episodeId)
        val episode = graph.getEpisode.await(episodeId) ?: return null
        val anime = graph.getAnime.await(episode.animeId) ?: return null
        val video = withIOContext { bestVideo(anime, episode) } ?: return null
        return DlnaEpisodeVideo(video, startPositionMs(episode) / 1000.0)
    }

    /**
     * Whether the [video] handed over by the player can be cast: its link may have expired while
     * it sat paused, and AV1 streams don't decode on DLNA TVs. A rejected one counts as a tried
     * server, so another server is picked instead.
     */
    private suspend fun stillCastable(episodeId: Long, video: Video): Boolean {
        if (!skipsAv1 && !checksLinks) return true
        val probe = codecProbe.probe(video)
        val castable = when (probe) {
            CastVideoProbe.PLAYABLE -> true
            CastVideoProbe.AV1 -> !skipsAv1
            CastVideoProbe.BROKEN -> !checksLinks
        }
        if (!castable) CastTriedServers.add(episodeId, CastTriedServers.serverOf(video))
        return castable
    }

    private fun dropCachedLinks(anime: Anime, episode: Episode) {
        graph.animeSourceManager.get(anime.source)?.let { EpisodeLoader.invalidateCache(context, episode, it) }
    }

    private class RetriedVideo(val anime: Anime, val episode: Episode, val video: Video)

    private suspend fun nextRetry(episodeId: Long): RetriedVideo? {
        val retry = CastTriedServers.nextRetry(episodeId)
        if (retry > MAX_OTHER_SERVERS) return null
        val episode = graph.getEpisode.await(episodeId) ?: return null
        val anime = graph.getAnime.await(episode.animeId) ?: return null
        // Cached links of every server may have expired just the same.
        dropCachedLinks(anime, episode)
        val video = withIOContext {
            if (retry == 0) {
                bestVideo(anime, episode, excluded = emptySet(), preferred = CastTriedServers.lastOf(episodeId))
            } else {
                bestVideo(anime, episode)
            }
        } ?: return null
        return RetriedVideo(anime, episode, video)
    }

    // The renderer plays one video at a time: the app keeps the queue and sends each episode when its
    // turn comes. The video is resolved inside the send, so the controls show it loading meanwhile.
    private suspend fun sendToDlna(
        anime: Anime,
        episode: Episode,
        video: Video?,
        mode: CastSendMode,
        quiet: Boolean,
    ): Boolean {
        val playback = graph.dlnaPlayback
        val renderer = playback.state.value.renderer ?: return false
        val item = DlnaQueueItem(
            media = DlnaMedia.of(castEpisodeInfo(anime, episode)),
            episodeId = episode.id,
            sourceId = anime.source,
        )
        if (mode == CastSendMode.ADD_TO_QUEUE && playback.state.value.hasActiveVideo) {
            withUIContext { playback.enqueue(item) }
            if (!quiet) context.toast(TLMR.strings.cast_video_added_to_queue)
            return true
        }
        val job = withUIContext {
            playback.send(
                renderer = renderer,
                item = item,
                startSeconds = startPositionMs(episode) / 1000.0,
                getVideo = {
                    video?.takeIf { stillCastable(episode.id, it) }
                        ?: withIOContext { bestVideo(anime, episode) }
                },
                source = { graph.animeSourceManager.get(anime.source) as? AnimeHttpSource },
                onPlaying = { if (opensControls) openDlnaControls(context) },
            )
        } ?: return false
        job.join()
        val sent = playback.lastSendSucceeded
        if (!sent && !quiet) context.toast(TLMR.strings.cast_error_loading)
        return sent
    }

    private suspend fun castEpisodeInfo(anime: Anime, episode: Episode) = episodeInfoReader.read(anime, episode)

    /** Whether a cast device of any backend is still connected, e.g. to stop sending a batch after a disconnect. */
    internal suspend fun hasConnectedDevice(): Boolean = when {
        graph.dlnaPlayback.state.value.renderer != null -> true

        usesDirectCast(context) -> graph.directCastController.session.value != null

        // A suspended session reconnecting (Wi-Fi blip, microG) hasn't disconnected yet.
        else -> withUIContext {
            runCatching {
                CastContext.getSharedInstance(context).sessionManager.currentCastSession
                    ?.let { it.isConnected || it.isConnecting }
            }.getOrNull() == true
        }
    }

    /** Returns once a device that was connected (or gets connected meanwhile) disconnects. */
    internal suspend fun awaitDisconnect() {
        while (!hasConnectedDevice()) delay(CONNECTION_POLL_MS)
        while (hasConnectedDevice()) delay(CONNECTION_POLL_MS)
    }

    private fun connectedSession(): CastSession? =
        runCatching { CastContext.getSharedInstance(context).sessionManager.currentCastSession }.getOrNull()
            ?.takeIf { it.isConnected }

    // Null when the user backs out of the device picker, which never reports it.
    private suspend fun awaitSession(): CastSession? = withTimeoutOrNull(DEVICE_PICK_TIMEOUT) {
        suspendCancellableCoroutine { continuation ->
            castWhenConnected(context) { session -> if (continuation.isActive) continuation.resume(session) }
        }
    }

    /**
     * The video to cast, skipping the [excluded] servers (by default the ones the episode already
     * went to the device from) and trying the [preferred] one first.
     */
    private suspend fun bestVideo(
        anime: Anime,
        episode: Episode,
        excluded: Set<String> = CastTriedServers.of(episode.id),
        preferred: String? = null,
    ): Video? {
        val source = graph.animeSourceManager.get(anime.source) ?: return null
        return try {
            val hosters = EpisodeLoader.getHosters(context, episode, anime, source)
                .sortedByDescending { it.hosterName == preferred }
            val picked = if (skipsAv1 || checksLinks || CastTriedServers.refusedAv1(episode.id)) {
                bestCastableVideo(episode.id, source, hosters, excluded)
            } else {
                HosterLoader.getBestHosterVideo(context, source, hosters) { hoster, listed ->
                    CastTriedServers.isTried(excluded, hoster, listed)
                }
            } ?: return null
            CastTriedServers.add(episode.id, CastTriedServers.serverOf(picked.first, picked.second))
            picked.second
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.ERROR, e) { "Cast: couldn't resolve a video for episode ${episode.id}" }
            null
        }
    }

    // Servers are tried in the user's priority order, skipping links the host already refuses.
    // An AV1 video is only sent when every server offers AV1; the caller then warns about it. Once the
    // device refused the episode in AV1 it isn't sent in that format again.
    // Servers are skipped rather than links: the listed link differs from the resolved one.
    private suspend fun bestCastableVideo(
        episodeId: Long,
        source: AnimeSource,
        hosters: List<Hoster>,
        triedServers: Set<String>,
    ): Pair<Hoster, Video>? {
        val refusedAv1 = CastTriedServers.refusedAv1(episodeId)
        val skippedServers = triedServers.toMutableSet()
        var av1Video: Pair<Hoster, Video>? = null
        while (true) {
            val picked = HosterLoader.getBestHosterVideo(context, source, hosters) { hoster, listed ->
                CastTriedServers.isTried(skippedServers, hoster, listed)
            } ?: return av1Video
            val server = CastTriedServers.serverOf(picked.first, picked.second)
            when (codecProbe.probe(picked.second)) {
                CastVideoProbe.PLAYABLE -> return picked

                CastVideoProbe.AV1 -> when {
                    refusedAv1 -> CastTriedServers.add(episodeId, server)
                    skipsAv1 -> av1Video = av1Video ?: picked
                    else -> return picked
                }

                CastVideoProbe.BROKEN -> CastTriedServers.add(episodeId, server)
            }
            skippedServers += server
        }
    }

    /**
     * Opens the controls when the device already plays the episode, at [livePositionMs]. Loading the
     * same stream again restarted it a few seconds back, and some receivers then froze without audio.
     * A batch send ([openControls] false) still keeps the playing episode but leaves the screen alone.
     */
    private suspend fun continuesOnDevice(livePositionMs: Long?, openControls: Boolean): Boolean {
        if (livePositionMs == null || !graph.playerPreferences.castContinueSameEpisode().get()) return false
        if (!openControls) return true
        withUIContext {
            if (usesDirectCast(context)) {
                DirectCastActivity.open(context)
            } else {
                context.startActivity(Intent(context, ExpandedControlsActivity::class.java))
            }
        }
        return true
    }

    /**
     * Where [episodeId] was left, for going back to it: the queue only knows where it was when it was
     * queued. Null when the library doesn't have it.
     */
    suspend fun savedPositionMs(episodeId: Long): Long? = graph.getEpisode.await(episodeId)?.let(::startPositionMs)

    // The saved position trails the device by up to one save interval, so a live one wins over it.
    private fun startPositionMs(episode: Episode): Long =
        episode.resumePositionMs(graph.playerPreferences.preserveWatchingPosition().get())

    private fun loadRequest(
        mediaInfo: MediaInfo,
        startMs: Long,
        playbackRate: Double = graph.playerPreferences.castPlaybackSpeed().get().toDouble(),
    ) = MediaLoadRequestData.Builder()
        .setMediaInfo(mediaInfo)
        .setAutoplay(true)
        .setCurrentTime(startMs)
        .setPlaybackRate(playbackRate)
        .build()

    private suspend fun sendToDirectCast(
        mediaInfo: MediaInfo,
        startMs: Long,
        mode: CastSendMode,
        quiet: Boolean,
    ): Boolean {
        val controller = graph.directCastController
        if (controller.session.value == null) {
            if (!quiet) context.toast(TLMR.strings.cast_not_connected)
            return false
        }
        val request = loadRequest(mediaInfo, startMs).toJson().toString()
        return try {
            val playsNow = if (mode == CastSendMode.ADD_TO_QUEUE) {
                controller.enqueue(request)
            } else {
                controller.play(request)
                true
            }
            if (playsNow) {
                if (opensControls) DirectCastActivity.open(context)
            } else if (!quiet) {
                context.toast(TLMR.strings.cast_video_added_to_queue)
            }
            true
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.ERROR, e) { "Direct cast: couldn't load the episode" }
            if (!quiet) context.toast(TLMR.strings.cast_error_loading)
            false
        }
    }

    private suspend fun sendToGoogleCast(
        session: CastSession,
        mediaInfo: MediaInfo,
        startMs: Long,
        mode: CastSendMode,
        quiet: Boolean,
        reportFailure: Boolean,
    ): Boolean {
        val client = session.remoteMediaClient ?: return false
        val playerState = client.mediaStatus?.playerState
        val somethingLoaded = playerState != null && playerState != MediaStatus.PLAYER_STATE_IDLE
        if (mode == CastSendMode.ADD_TO_QUEUE && somethingLoaded) {
            val item = MediaQueueItem.Builder(mediaInfo)
                .setAutoplay(true)
                .setStartTime(startMs / 1000.0)
                .build()
            val result = client.queueAppendItem(item, null).awaitResult()
            if (!result.status.isSuccess) {
                logcat(LogPriority.ERROR) { "Cast device couldn't queue the episode: ${result.status}" }
            }
            if (!quiet && (result.status.isSuccess || reportFailure)) {
                val message = if (result.status.isSuccess) {
                    TLMR.strings.cast_video_added_to_queue
                } else {
                    TLMR.strings.cast_error_loading
                }
                context.toast(message)
            }
            return result.status.isSuccess
        }
        val playbackRate = CastPlaybackSpeed(graph.playerPreferences).forLoad(client, mediaInfo)
        val result = client.load(loadRequest(mediaInfo, startMs, playbackRate)).awaitResult()
        if (result.status.isSuccess) {
            GoogleCastStoppedQueue.clear()
            if (opensControls) context.startActivity(Intent(context, ExpandedControlsActivity::class.java))
        } else {
            logcat(LogPriority.ERROR) { "Cast device couldn't load the episode: ${result.status}" }
            if (!quiet && reportFailure) context.toast(TLMR.strings.cast_error_loading)
        }
        return result.status.isSuccess
    }

    companion object {
        private const val CONNECTION_POLL_MS = 1_000L
        private const val MAX_OTHER_SERVERS = 2
        private val LOCAL_SERVER_START = 3.seconds
        private val DEVICE_PICK_TIMEOUT = 2.minutes

        /** Whether a cast device is connected, through any backend. */
        fun isConnected(context: Context): Boolean {
            if (context.appGraph.directCastController.session.value != null) return true
            if (context.appGraph.dlnaPlayback.state.value.renderer != null) return true
            val castContext = runCatching { CastContext.getSharedInstance(context) }.getOrNull() ?: return false
            return castContext.sessionManager.currentCastSession?.isConnected == true
        }

        /** Whether casting goes through the direct backend: its session is connected, or it is the one in use. */
        fun usesDirectCast(context: Context): Boolean {
            val direct = context.appGraph.directCastController
            if (direct.session.value != null || direct.interrupted.value != null) return true
            val preference = context.appGraph.playerPreferences.castBackend().get()
            return CastBackend.resolve(
                preference = preference,
                playServicesAvailable = preference != CastBackend.DIRECT && isPlayServicesAvailable(context),
            ) == CastBackend.DIRECT
        }
    }
}

internal data class DownloadedCastEpisode(val anime: Anime, val episode: Episode, val video: Video)
