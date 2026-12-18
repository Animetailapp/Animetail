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
import com.google.android.gms.common.api.PendingResult
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastActivity
import eu.kanade.tachiyomi.ui.player.loader.EpisodeLoader
import eu.kanade.tachiyomi.ui.player.loader.HosterLoader
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CancellationException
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

/**
 * Sends episodes to the cast device from outside the player, through whichever backend is in use.
 *
 * @param context an activity context: Google Cast shows its device picker when nothing is connected.
 */
class EpisodeCastSender(private val context: Context) {

    private val graph get() = context.appGraph
    private val codecProbe by lazy { CastCodecProbe(graph.networkHelper.client) }
    private val skipsAv1 get() = graph.playerPreferences.castSkipAv1Videos().get()
    private val checksLinks get() = graph.playerPreferences.castRetryOtherServer().get()

    /**
     * Plays [episode] on the device, or queues it after what plays there with
     * [CastSendMode.ADD_TO_QUEUE]. Without [video], the one the player would pick is resolved.
     * Waits for the device's answer, so episodes sent one after another keep their order.
     *
     * @param quiet leaves the success and failure messages to the caller, as when sending several.
     * @return whether the device took the episode.
     */
    suspend fun send(
        anime: Anime,
        episode: Episode,
        mode: CastSendMode,
        video: Video? = null,
        quiet: Boolean = false,
    ): Boolean {
        CastTriedServers.forget(episode.id)
        video?.let { CastTriedServers.add(episode.id, CastTriedServers.serverOf(it)) }
        val castVideo = video ?: withIOContext { bestVideo(anime, episode) }
        if (castVideo == null) {
            if (!quiet) context.toast(TLMR.strings.cast_episode_no_video)
            return false
        }
        if (skipsAv1 && codecProbe.isAv1(castVideo)) context.toast(TLMR.strings.cast_av1_warning)
        val mediaInfo = CastMediaBuilder(context).buildMediaInfo(castVideo, castEpisodeInfo(anime, episode))
        val startMs = startPositionMs(episode)
        if (usesDirectCast(context)) return withUIContext { sendToDirectCast(mediaInfo, startMs, mode, quiet) }
        val session = withUIContext { awaitSession() } ?: return false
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
            firstAnime.title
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
            request = retryRequest(episodeId) ?: break
        }
        if (!quiet) context.toast(TLMR.strings.cast_error_loading)
        return false
    }

    /**
     * [episodeId] again after the device couldn't play it: hosters like MEGA hand out links that
     * answer 403 by the time a queued episode plays. The first retry asks the same server for a
     * fresh link; the next [MAX_OTHER_SERVERS] go to servers the episode wasn't sent from yet.
     * Null once those ran out or no video was found.
     */
    suspend fun retryRequest(episodeId: Long): MediaLoadRequestData? {
        val retry = CastTriedServers.nextRetry(episodeId)
        if (retry > MAX_OTHER_SERVERS) return null
        val episode = graph.getEpisode.await(episodeId) ?: return null
        val anime = graph.getAnime.await(episode.animeId) ?: return null
        // Cached links of every server may have expired just the same.
        graph.animeSourceManager.get(anime.source)?.let { EpisodeLoader.invalidateCache(context, episode, it) }
        val video = withIOContext {
            if (retry == 0) {
                bestVideo(anime, episode, excluded = emptySet(), preferred = CastTriedServers.lastOf(episodeId))
            } else {
                bestVideo(anime, episode)
            }
        } ?: return null
        val mediaInfo = CastMediaBuilder(context).buildMediaInfo(video, castEpisodeInfo(anime, episode))
        return loadRequest(mediaInfo, startPositionMs(episode))
    }

    private fun castEpisodeInfo(anime: Anime, episode: Episode) = CastEpisodeInfo(
        episodeId = episode.id,
        source = graph.animeSourceManager.get(anime.source),
        animeTitle = anime.title,
        episodeName = episode.name,
        thumbnailUrl = anime.thumbnailUrl,
    )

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
            val picked = if (skipsAv1 || checksLinks) {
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
    // An AV1 video is only sent when every server offers AV1; the caller then warns about it.
    // Servers are skipped rather than links: the listed link differs from the resolved one.
    private suspend fun bestCastableVideo(
        episodeId: Long,
        source: AnimeSource,
        hosters: List<Hoster>,
        triedServers: Set<String>,
    ): Pair<Hoster, Video>? {
        val skippedServers = triedServers.toMutableSet()
        var av1Video: Pair<Hoster, Video>? = null
        while (true) {
            val picked = HosterLoader.getBestHosterVideo(context, source, hosters) { hoster, listed ->
                CastTriedServers.isTried(skippedServers, hoster, listed)
            } ?: return av1Video
            val server = CastTriedServers.serverOf(picked.first, picked.second)
            when (codecProbe.probe(picked.second)) {
                CastVideoProbe.PLAYABLE -> return picked
                CastVideoProbe.AV1 -> if (skipsAv1) av1Video = av1Video ?: picked else return picked
                CastVideoProbe.BROKEN -> CastTriedServers.add(episodeId, server)
            }
            skippedServers += server
        }
    }

    // Same rule as the player: a seen episode starts over unless the user keeps watched positions.
    private fun startPositionMs(episode: Episode): Long {
        val keepsPosition = graph.playerPreferences.preserveWatchingPosition().get()
        return if (episode.seen && !keepsPosition) 0L else episode.lastSecondSeen
    }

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
            context.toast(TLMR.strings.cast_not_connected)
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
                DirectCastActivity.open(context)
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
            context.startActivity(Intent(context, ExpandedControlsActivity::class.java))
        } else {
            logcat(LogPriority.ERROR) { "Cast device couldn't load the episode: ${result.status}" }
            if (!quiet && reportFailure) context.toast(TLMR.strings.cast_error_loading)
        }
        return result.status.isSuccess
    }

    private suspend fun PendingResult<RemoteMediaClient.MediaChannelResult>.awaitResult() =
        suspendCancellableCoroutine { continuation -> setResultCallback { continuation.resume(it) } }

    companion object {
        private const val MAX_OTHER_SERVERS = 2
        private val DEVICE_PICK_TIMEOUT = 2.minutes

        /** Whether a cast device is connected, through either backend. */
        fun isConnected(context: Context): Boolean {
            if (context.appGraph.directCastController.session.value != null) return true
            val castContext = runCatching { CastContext.getSharedInstance(context) }.getOrNull() ?: return false
            return castContext.sessionManager.currentCastSession?.isConnected == true
        }

        /** Whether casting goes through the direct backend: its session is connected, or it is the one in use. */
        fun usesDirectCast(context: Context): Boolean {
            if (context.appGraph.directCastController.session.value != null) return true
            val preference = context.appGraph.playerPreferences.castBackend().get()
            return CastBackend.resolve(
                preference = preference,
                playServicesAvailable = preference != CastBackend.DIRECT && isPlayServicesAvailable(context),
            ) == CastBackend.DIRECT
        }
    }
}

internal data class DownloadedCastEpisode(val anime: Anime, val episode: Episode, val video: Video)
