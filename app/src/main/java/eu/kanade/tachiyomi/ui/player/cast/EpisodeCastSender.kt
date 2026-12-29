package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import android.content.Intent
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaLoadRequestData
import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import com.google.android.gms.common.api.PendingResult
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.ui.player.loader.EpisodeLoader
import eu.kanade.tachiyomi.ui.player.loader.HosterLoader
import eu.kanade.tachiyomi.ui.player.utils.resumePositionMs
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import logcat.LogPriority
import mihon.app.di.appGraph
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
        val source = graph.animeSourceManager.get(anime.source)
        val livePositionMs = withUIContext { CastProgressSync.livePositionMs(context, episode.id) }
        val keepsPlaying = mode != CastSendMode.ADD_TO_QUEUE && video == null &&
            continuesOnDevice(livePositionMs, openControls = !quiet)
        if (keepsPlaying) return true
        val castVideo = video ?: withIOContext { bestVideo(anime, episode) }
        if (castVideo == null) {
            if (!quiet) context.toast(TLMR.strings.cast_episode_no_video)
            return false
        }
        if (skipsAv1 && codecProbe.isAv1(castVideo)) context.toast(TLMR.strings.cast_av1_warning)
        val mediaInfo = CastMediaBuilder(context).buildMediaInfo(
            castVideo,
            CastEpisodeInfo(
                episodeId = episode.id,
                source = source,
                animeTitle = anime.title,
                episodeName = episode.name,
                thumbnailUrl = anime.thumbnailUrl,
            ),
        )
        return withUIContext {
            val startMs = livePositionMs ?: startPositionMs(episode)
            if (usesDirectCast(context)) {
                sendToDirectCast(mediaInfo, startMs, mode, quiet)
            } else {
                val session = awaitSession() ?: return@withUIContext false
                sendToGoogleCast(session, mediaInfo, startMs, mode, quiet)
            }
        }
    }

    // Null when the user backs out of the device picker, which never reports it.
    private suspend fun awaitSession(): CastSession? = withTimeoutOrNull(DEVICE_PICK_TIMEOUT) {
        suspendCancellableCoroutine { continuation ->
            castWhenConnected(context) { session -> if (continuation.isActive) continuation.resume(session) }
        }
    }

    private suspend fun bestVideo(anime: Anime, episode: Episode): Video? {
        val source = graph.animeSourceManager.get(anime.source) ?: return null
        return try {
            val hosters = EpisodeLoader.getHosters(context, episode, anime, source)
            if (skipsAv1) {
                bestVideoWithoutAv1(source, hosters)
            } else {
                HosterLoader.getBestVideo(context, source, hosters)
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.ERROR, e) { "Cast: couldn't resolve a video for episode ${episode.id}" }
            null
        }
    }

    // An AV1 video is only sent when every server offers AV1; the caller then warns about it.
    // Each round excludes the AV1 links found so far, so the search ends once the hosters run out.
    private suspend fun bestVideoWithoutAv1(source: AnimeSource, hosters: List<Hoster>): Video? {
        val av1Urls = mutableSetOf<String>()
        var av1Video: Video? = null
        while (true) {
            val video = HosterLoader.getBestHosterVideo(context, source, hosters) { _, listed ->
                listed.videoUrl in av1Urls
            }?.second ?: return av1Video
            if (!codecProbe.isAv1(video)) return video
            av1Video = av1Video ?: video
            av1Urls += video.videoUrl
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
            if (!usesDirectCast(context)) {
                context.startActivity(Intent(context, ExpandedControlsActivity::class.java))
            }
        }
        return true
    }

    // Same rule as the player: a seen episode starts over unless the user keeps watched positions.
    // The saved position trails the device by up to one save interval, so a live one wins over it.
    private fun startPositionMs(episode: Episode): Long =
        episode.resumePositionMs(graph.playerPreferences.preserveWatchingPosition().get())

    private fun loadRequest(mediaInfo: MediaInfo, startMs: Long) = MediaLoadRequestData.Builder()
        .setMediaInfo(mediaInfo)
        .setAutoplay(true)
        .setCurrentTime(startMs)
        .setPlaybackRate(graph.playerPreferences.castPlaybackSpeed().get().toDouble())
        .build()

    /** The direct backend has no queue, so it always plays the episode right away. */
    private suspend fun sendToDirectCast(
        mediaInfo: MediaInfo,
        startMs: Long,
        mode: CastSendMode,
        quiet: Boolean,
    ): Boolean {
        val session = graph.directCastController.session.value
        if (session == null) {
            context.toast(TLMR.strings.cast_not_connected)
            return false
        }
        if (mode == CastSendMode.ADD_TO_QUEUE && !quiet) context.toast(TLMR.strings.cast_queue_unsupported)
        return try {
            session.load(loadRequest(mediaInfo, startMs).toJson().toString())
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
            if (!quiet) {
                val message = if (result.status.isSuccess) {
                    TLMR.strings.cast_video_added_to_queue
                } else {
                    TLMR.strings.cast_error_loading
                }
                context.toast(message)
            }
            return result.status.isSuccess
        }
        val result = client.load(loadRequest(mediaInfo, startMs)).awaitResult()
        if (result.status.isSuccess) {
            context.startActivity(Intent(context, ExpandedControlsActivity::class.java))
        } else {
            logcat(LogPriority.ERROR) { "Cast device couldn't load the episode: ${result.status}" }
            if (!quiet) context.toast(TLMR.strings.cast_error_loading)
        }
        return result.status.isSuccess
    }

    private suspend fun PendingResult<RemoteMediaClient.MediaChannelResult>.awaitResult() =
        suspendCancellableCoroutine { continuation -> setResultCallback { continuation.resume(it) } }

    companion object {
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
