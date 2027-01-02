package eu.kanade.tachiyomi.data.download.anime.model

import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.network.ProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.interactor.GetEpisode
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.source.anime.service.AnimeSourceManager

/**
 * One entry of the download queue. Entries are compared by identity: [video] and the other state
 * change while it downloads, and the downloader keys its running jobs by entry, so a value-based
 * equality made a download with a newly picked video look like another one and start it again.
 */
class AnimeDownload(
    val source: AnimeHttpSource,
    val anime: Anime,
    val episode: Episode,
    val changeDownloader: Boolean = false,
    var video: Video? = null,
    /**
     * Whether the library update queued it as a new episode, so that the auto-download
     * restrictions apply to it (see [eu.kanade.tachiyomi.data.download.anime.AnimeDownloadConditions]).
     */
    val automatic: Boolean = false,
) : ProgressListener {

    /**
     * The fallback source [video] comes from (see `CrossSourceFallback`), when none of the episode's
     * videos worked on [source] or the user picked it in the player; null for [source] itself. The episode is still saved as the
     * anime's own.
     */
    @Transient
    var videoSource: AnimeHttpSource? = null

    /** The source to load and download [video] with. */
    val videoHttpSource: AnimeHttpSource
        get() = videoSource ?: source

    /**
     * Puts back the video the download was queued with (null to pick one) and its [videoSource],
     * when an attempt didn't finish. A video the attempt picked from a fallback source goes along
     * with that source, so the next attempt can still switch videos and sources.
     */
    fun restoreQueuedVideo(queuedVideo: Video?, queuedVideoSource: AnimeHttpSource?) {
        video = queuedVideo
        videoSource = queuedVideoSource
    }

    @Transient
    private val _statusFlow = MutableStateFlow(State.NOT_DOWNLOADED)

    @Transient
    val statusFlow = _statusFlow.asStateFlow()
    var status: State
        get() = _statusFlow.value
        set(status) {
            _statusFlow.value = status
        }

    /**
     * How [video] is shown in the queue when it was picked from the episode's videos. The queue is
     * stored with it but without [video], so a restored download uses it to find the video again.
     */
    @Transient
    var videoLabel: String? = null

    /** The server and title of the video being downloaded, which the parts kept of it belong to. */
    @Transient
    var downloadingVideoLabel: String? = null

    /**
     * The videos that failed before the user picked another one to retry with, so they stay
     * listed as failed and aren't offered again.
     */
    @Transient
    var earlierFailedVideos: List<String> = emptyList()

    @Transient
    private val _failureFlow = MutableStateFlow<Failure?>(null)

    /**
     * Why the download failed. Set along with the ERROR state when the download gave up, and null
     * when it was only interrupted (paused, network lost), which starts again with the queue. A
     * failed download stays failed until it's retried.
     */
    @Transient
    val failureFlow = _failureFlow.asStateFlow()
    var failure: Failure?
        get() = _failureFlow.value
        set(value) {
            _failureFlow.value = value
        }

    @Transient
    private val _pausedFlow = MutableStateFlow(false)

    /** Whether the user paused this download alone; the downloader skips it until it's resumed. */
    @Transient
    val pausedFlow = _pausedFlow.asStateFlow()
    var paused: Boolean
        get() = _pausedFlow.value
        set(value) {
            _pausedFlow.value = value
        }

    fun fail(failure: Failure) {
        this.failure = failure
        paused = false
        status = State.ERROR
    }

    /**
     * Queues the failed download again. With [video], one of the episode's other videos picked by
     * the user, the videos that failed so far stay listed as failed; without it, the download
     * starts over.
     *
     * @param videoLabel how [video] is shown in the queue.
     */
    fun resetForRetry(video: Video? = null, videoLabel: String? = null) {
        earlierFailedVideos = if (video != null) failure?.failedVideos.orEmpty() else emptyList()
        if (video != null) {
            this.video = video
            this.videoLabel = videoLabel
            // The videos to retry with are listed from the anime's own source
            videoSource = null
        }
        failure = null
        paused = false
        progress = 0
        conversion = null
        status = State.QUEUE
    }

    /**
     * @property reason the last error.
     * @property failedVideos the videos that failed, in the order they were tried.
     */
    @Serializable
    data class Failure(val reason: String, val failedVideos: List<String>)

    @Transient
    private val progressStateFlow = MutableStateFlow(0)

    @Transient
    val progressFlow = progressStateFlow.asStateFlow()
    var progress: Int
        get() = progressStateFlow.value
        set(value) {
            progressStateFlow.value = value
        }

    @Transient
    private val conversionStateFlow = MutableStateFlow<Float?>(null)

    /** How far converting the downloaded video is, from 0 to 1, or null when not converting. */
    @Transient
    val conversionFlow = conversionStateFlow.asStateFlow()
    var conversion: Float?
        get() = conversionStateFlow.value
        set(value) {
            conversionStateFlow.value = value
        }

    @Transient
    private val transferStateFlow = MutableStateFlow<Transfer?>(null)

    /**
     * The latest raw progress report of the running download attempt, or null before its first
     * report. Each attempt starts over from null. The download queue derives speed and time left
     * from consecutive reports.
     */
    @Transient
    val transferFlow = transferStateFlow.asStateFlow()
    var transfer: Transfer?
        get() = transferStateFlow.value
        set(value) {
            transferStateFlow.value = value
        }

    /**
     * Cumulative progress of one download attempt at [atMs] (`SystemClock.elapsedRealtime`).
     * [totalBytes] and [durationMs] are null when unknown, e.g. HLS has no total size and a stream
     * without a known duration has neither.
     */
    data class Transfer(
        val atMs: Long,
        val bytes: Long,
        val totalBytes: Long?,
        val mediaMs: Long,
        val durationMs: Long?,
    )

    @Transient
    private val activeStateFlow = MutableStateFlow(false)

    /**
     * Whether the downloader is working on this download, including the time spent finding a
     * working video before it starts transferring (status is still QUEUE then).
     */
    @Transient
    val activeFlow = activeStateFlow.asStateFlow()
    var active: Boolean
        get() = activeStateFlow.value
        set(value) {
            activeStateFlow.value = value
        }

    /**
     * Updates the status of the download
     *
     * @param bytesRead the updated TOTAL number of bytes read (not a partial increment)
     * @param contentLength the updated content length
     * @param done whether progress has completed or not
     */
    override fun update(bytesRead: Long, contentLength: Long, done: Boolean) {
        val newProgress = if (contentLength > 0) {
            (100 * bytesRead / contentLength).toInt()
        } else {
            -1
        }
        if (progress != newProgress) progress = newProgress
    }

    enum class State(val value: Int) {
        NOT_DOWNLOADED(0),
        QUEUE(1),
        DOWNLOADING(2),
        DOWNLOADED(3),
        ERROR(4),
    }

    companion object {
        suspend fun fromEpisodeId(
            episodeId: Long,
            getEpisode: GetEpisode,
            getAnimeById: GetAnime,
            sourceManager: AnimeSourceManager,
        ): AnimeDownload? {
            val episode = getEpisode.await(episodeId) ?: return null
            val anime = getAnimeById.await(episode.animeId) ?: return null
            val source = sourceManager.get(anime.source) as? AnimeHttpSource ?: return null

            return AnimeDownload(source, anime, episode)
        }
    }
}
