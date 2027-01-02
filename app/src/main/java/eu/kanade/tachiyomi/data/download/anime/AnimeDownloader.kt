package eu.kanade.tachiyomi.data.download.anime

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.core.net.toUri
import aniyomi.core.common.torrent.TorrentFileIndex
import aniyomi.core.common.torrent.TorrentPreferences
import aniyomi.core.common.torrent.TorrentServerApi
import aniyomi.core.common.torrent.TorrentServerUtils
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.FFmpegSession
import com.arthenica.ffmpegkit.FFprobeKit
import com.arthenica.ffmpegkit.Level
import com.arthenica.ffmpegkit.LogCallback
import com.arthenica.ffmpegkit.LogRedirectionStrategy
import com.arthenica.ffmpegkit.StatisticsCallback
import com.hippo.unifile.UniFile
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.animesource.UnmeteredSource
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.Track
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.data.fallback.CrossSourceFallback
import eu.kanade.tachiyomi.data.library.anime.AnimeLibraryUpdateNotifier
import eu.kanade.tachiyomi.data.notification.NotificationHandler
import eu.kanade.tachiyomi.data.opdetect.OpeningEndingDetectionJob
import eu.kanade.tachiyomi.data.player.service.SourceServerLeases
import eu.kanade.tachiyomi.data.subtitle.OnlineSubtitles
import eu.kanade.tachiyomi.data.torrent.service.TorrentServerService
import eu.kanade.tachiyomi.network.HttpException
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import eu.kanade.tachiyomi.ui.player.controls.components.sheets.HosterState
import eu.kanade.tachiyomi.ui.player.loader.EpisodeLoader
import eu.kanade.tachiyomi.ui.player.loader.HosterLoader
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.ui.player.utils.DownloadSegmentStamps.Companion.toSegmentType
import eu.kanade.tachiyomi.util.storage.DiskUtil
import eu.kanade.tachiyomi.util.storage.renameToOrCopy
import eu.kanade.tachiyomi.util.storage.toFFmpegString
import eu.kanade.tachiyomi.util.system.copyToClipboard
import eu.kanade.tachiyomi.util.system.isCharging
import eu.kanade.tachiyomi.util.system.networkStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import logcat.LogPriority
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.storage.extension
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.items.episode.segment.interactor.SetEpisodeSegments
import tachiyomi.domain.items.episode.segment.model.EpisodeSegment
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * This class is the one in charge of downloading episodes.
 *
 * Its queue contains the list of episodes to download. In order to download them, the downloader
 * subscription must be running and the list of episodes must be sent to them by [downloaderJob].
 *
 * The queue manipulation must be done in one thread (currently the main thread) to avoid unexpected
 * behavior, but it's safe to read it from multiple threads.
 */
@Inject
@SingleIn(AppScope::class)
class AnimeDownloader(
    private val context: Context,
    private val provider: AnimeDownloadProvider,
    private val cache: AnimeDownloadCache,
    private val sourceManager: AnimeSourceManager,
    private val torrentServerApi: TorrentServerApi,
    private val torrentServerUtils: TorrentServerUtils,
    private val torrentPreferences: TorrentPreferences,
    private val store: AnimeDownloadStore,
    private val notifier: AnimeDownloadNotifier,
    private val preferences: DownloadPreferences,
    private val playerPreferences: PlayerPreferences,
    private val setEpisodeSegments: SetEpisodeSegments,
    private val issueLog: AnimeDownloadIssueLog,
    private val crossSourceFallback: CrossSourceFallback,
    private val onlineSubtitles: OnlineSubtitles,
) {
    /**
     * Queue where active downloads are kept.
     */
    private val _queueState = MutableStateFlow<List<AnimeDownload>>(emptyList())
    val queueState = _queueState.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Where FFmpeg writes downloads to a document tree (see [FFmpegOutputCache]). Not in a cache
     * directory: the system deletes files there when storage runs low, even while FFmpeg writes them.
     */
    private val ffmpegOutputCache by lazy {
        FFmpegOutputCache(File(context.getExternalFilesDir(null) ?: context.filesDir, "ffmpeg_tmp"))
    }

    private val converter by lazy { DownloadConverter(context, preferences, ffmpegOutputCache) }

    /** Shared by all downloads, so the limit is for their total speed. */
    private val speedLimiter = DownloadSpeedLimiter { preferences.episodeDownloadSpeedLimit.get() }

    /** Counts retries and pauses, so the running downloader selects the active downloads again. */
    private val selectionChanges = MutableStateFlow(0)

    /**
     * Held while retrying downloads and while the downloader decides to stop, so a retry either
     * comes before that decision and keeps it running, or after it and starts it again.
     */
    private val selectionLock = Any()

    /** Held while an episode downloads, see [launchDownloadJob]. */
    private val episodeLocks = ConcurrentHashMap<Long, Mutex>()

    /**
     * Which downloads the device conditions hold back, kept up to date by [AnimeDownloadJob] while
     * it runs. Held downloads stay queued and are skipped until the conditions are met.
     */
    private val holds = MutableStateFlow(AnimeDownloadConditions.Holds.NONE)

    /** Episodes the library update queued that downloaded since the last summary notification. */
    private val automaticDownloaded = mutableListOf<AnimeDownload>()

    /**
     * Job object for download queue management
     */
    private var downloaderJob: Job? = null

    /**
     * Whether the downloader is running.
     */
    val isRunning: Boolean
        get() = downloaderJob?.isActive ?: false

    /**
     * Restores the queue saved by [store] when the app last ran.
     */
    private val restoreJob = scope.launch {
        val episodes = async { store.restore() }
        addAllToQueue(episodes.await())
    }

    /**
     * Suspends until the saved queue has been restored, which waits for the sources to load.
     */
    suspend fun awaitQueueRestored() {
        restoreJob.join()
    }

    init {
        resumeWhenNetworkReturns()
    }

    /**
     * Resumes held downloads as soon as the network lets one of them run. The download job is also
     * scheduled to resume with WorkManager constraints, but WorkManager can run it minutes late,
     * e.g. under battery optimizations, so a short Wi-Fi drop left the queue paused for a while.
     * Each network change is checked against the same [AnimeDownloadConditions] the job holds
     * downloads by, including a change from a metered to an unmetered network, and a change of the
     * download restrictions. Charging is left to the job's WorkManager constraints.
     * [AnimeDownloadJob.retryHeld] does nothing unless a resume is scheduled and the job isn't running.
     */
    private fun resumeWhenNetworkReturns() {
        scope.launchIO {
            combine(
                context.networkStateFlow(),
                preferences.downloadOnlyOverWifi.changes(),
                preferences.autoDownloadDeviceRestrictions.changes(),
                ::Triple,
            ).collectLatest { (network, onlyOnWifi, restrictions) ->
                if (!network.isOnline) return@collectLatest
                // A network that comes and goes is waited out: collectLatest cancels this delay
                delay(NETWORK_RESUME_DELAY)
                if (isRunning) return@collectLatest
                val holds = AnimeDownloadConditions(onlyOnWifi, restrictions).holds(
                    AnimeDownloadConditions.DeviceState(
                        isOnline = network.isOnline,
                        isWifi = network.isWifi,
                        isUnmetered = network.isUnmetered,
                        isCharging = context.isCharging(),
                    ),
                )
                if (pendingDownloads().any { holds.of(it.automatic) == null }) AnimeDownloadJob.retryHeld(context)
            }
        }
    }

    /**
     * Starts the downloader. It doesn't do anything if it's already running or there isn't anything
     * to download.
     *
     * @return true if the downloader is started, false otherwise.
     */
    fun start(): Boolean {
        if (isRunning || queueState.value.isEmpty()) {
            return false
        }

        val pending = startableDownloads()
        if (pending.isEmpty()) return false
        pending.forEach { if (it.status != AnimeDownload.State.QUEUE) it.status = AnimeDownload.State.QUEUE }

        val availableSpace = provider.getAvailableSpace()
        if (isTooLowToDownload(availableSpace)) {
            logcat(LogPriority.WARN) { "Not starting the downloader: only $availableSpace bytes free" }
            notifier.onLowStorage(availableSpace)
            return false
        }
        notifier.dismissLowStorage()

        launchDownloaderJob()

        return true
    }

    /** Failed downloads stay failed, with their reason, until they're retried, and paused ones until they're resumed. */
    private fun startableDownloads() = queueState.value.filter {
        it.status != AnimeDownload.State.DOWNLOADED && it.failure == null && !it.paused
    }

    /** Pauses or resumes [downloads] alone; the rest of the queue goes on. */
    fun setPaused(downloads: List<AnimeDownload>, paused: Boolean) {
        synchronized(selectionLock) {
            downloads.forEach { it.paused = paused }
            store.updateStates(downloads)
            selectionChanges.update { it + 1 }
        }
    }

    /** Resumes the downloads paused alone when they're all that is left, so continuing the queue does something. */
    fun resumePausedIfNothingElseToStart() {
        if (startableDownloads().isEmpty()) setPaused(queueState.value.filter { it.paused }, paused = false)
    }

    fun setHolds(holds: AnimeDownloadConditions.Holds) {
        this.holds.value = holds
    }

    /** The queued downloads the downloader would start: not downloaded, failed or paused. */
    fun pendingDownloads(): List<AnimeDownload> {
        return queueState.value.filter(::isPending)
    }

    private fun isPending(download: AnimeDownload): Boolean {
        return download.status.value <= AnimeDownload.State.DOWNLOADING.value && !download.paused
    }

    /**
     * Stops the downloader.
     */
    fun stop(reason: String? = null) {
        cancelDownloaderJob()
        // Stopped for a reason (no network, held back by the device conditions), the interrupted
        // downloads wait in the queue to run again when the reason is gone
        val interrupted = if (reason != null) AnimeDownload.State.QUEUE else AnimeDownload.State.ERROR
        queueState.value
            .filter { it.status == AnimeDownload.State.DOWNLOADING }
            .forEach { it.status = if (it.paused) AnimeDownload.State.QUEUE else interrupted }

        if (reason != null) {
            notifier.onWarning(reason)
            return
        }

        if (queueState.value.isNotEmpty()) {
            notifier.onPaused()
        } else {
            notifier.onComplete()
        }

        AnimeDownloadJob.stop(context)
    }

    /**
     * Pauses the downloader
     */
    fun pause() {
        cancelDownloaderJob()
        queueState.value
            .filter { it.status == AnimeDownload.State.DOWNLOADING }
            .forEach { it.status = AnimeDownload.State.QUEUE }
    }

    /**
     * Pauses the whole queue because the download storage is almost full, instead of failing
     * [download] and then every download after it. Resuming checks the free space again.
     */
    private fun pauseForLowStorage(download: AnimeDownload, availableSpace: Long) {
        logcat(LogPriority.WARN) { "Only $availableSpace bytes free, pausing the downloader" }
        download.status = AnimeDownload.State.QUEUE
        pause()
        notifier.onLowStorage(availableSpace)
        AnimeDownloadJob.stop(context)
    }

    /**
     * Removes everything from the queue.
     */
    fun clearQueue() {
        cancelDownloaderJob()

        val episodeIds = queueState.value.map { it.episode.id }
        internalClearQueue()
        episodeIds.forEach(ffmpegOutputCache::delete)
        notifier.dismissProgress()
        // The new episodes that did download before the rest were cancelled
        notifyAutomaticDownloadsIfDone()
    }

    /**
     * Prepares the jobs to start downloading.
     */
    private fun launchDownloaderJob() {
        if (isRunning) return

        downloaderJob = scope.launchIO {
            // Left by downloads that were removed, or by attempts the app didn't live to clean up
            ffmpegOutputCache.clean(keepEpisodeIds = queueState.value.mapTo(mutableSetOf()) { it.episode.id })
            // Where earlier versions wrote them
            File(context.externalCacheDir ?: context.cacheDir, "ffmpeg_tmp").deleteRecursively()

            val activeDownloadsFlow = combine(
                queueState,
                holds,
                // "Maximum downloads": how many sources download at once
                preferences.numberOfDownloads.changes(),
                preferences.parallelDownloadsAnySource.changes(),
                // Retries and pauses leave the queue as it is, so they restart the selection of active downloads too
                selectionChanges,
            ) { queue, holds, slots, sameSource, _ ->
                DownloadSelection(queue, holds, slots, sameSource)
            }.transformLatest { (queue, holds, slots, sameSource) ->
                while (true) {
                    val activeDownloads = selectConcurrentDownloads(
                        queue = queue,
                        slots = slots,
                        anySource = sameSource,
                        // Ignore completed downloads and leave held ones queued
                        isRunnable = { isPending(it) && holds.of(it.automatic) == null },
                        source = { it.source },
                    )
                    emit(activeDownloads)

                    if (activeDownloads.isEmpty()) break

                    // Suspend until a download enters the ERROR state
                    val activeDownloadsErroredFlow =
                        combine(activeDownloads.map(AnimeDownload::statusFlow)) { states ->
                            states.contains(AnimeDownload.State.ERROR)
                        }.filter { it }
                    activeDownloadsErroredFlow.first()
                }

                synchronized(selectionLock) {
                    if (areAllAnimeDownloadsFinished()) stop()
                }
            }.distinctUntilChanged()

            // Use supervisorScope to cancel child jobs when the downloader job is cancelled
            supervisorScope {
                val downloadJobs = mutableMapOf<AnimeDownload, Job>()

                activeDownloadsFlow.collectLatest { activeDownloads ->
                    val downloadJobsToStop = downloadJobs.filter { it.key !in activeDownloads }
                    downloadJobsToStop.forEach { (download, job) ->
                        job.cancel()
                        downloadJobs.remove(download)
                        // Still queued (held back, moved down, or fewer downloads allowed at once), as in pause()
                        if (download.status == AnimeDownload.State.DOWNLOADING) {
                            download.status = AnimeDownload.State.QUEUE
                        }
                    }

                    val downloadsToStart = activeDownloads.filter { it !in downloadJobs }
                    downloadsToStart.forEach { download ->
                        downloadJobs[download] = launchDownloadJob(download)
                    }
                }
            }
        }
    }

    /**
     * Launch the job responsible for download a single video
     */
    private fun CoroutineScope.launchDownloadJob(download: AnimeDownload) = launchIO {
        // This try-catch manages the job cancellation
        try {
            // A cancelled job (paused, moved down the queue) can still be stopping FFmpeg or saving
            // its video when the episode starts again; the new job waits for it instead of sharing
            // the episode's files with it.
            episodeLocks.computeIfAbsent(download.episode.id) { Mutex() }.withLock {
                // Set under the lock, so a cancelled job that is still ending can't clear it
                download.active = true
                try {
                    downloadEpisode(download)
                } finally {
                    // Also when cancelled (paused, reordered): the next run reports from the start
                    download.active = false
                    download.transfer = null
                }
            }

            // Remove successful download from queue
            if (download.status == AnimeDownload.State.DOWNLOADED) {
                if (download.automatic) synchronized(automaticDownloaded) { automaticDownloaded += download }
                removeFromQueue(download)
                OpeningEndingDetectionJob.onEpisodeDownloaded(context, download.anime.id)
            }
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            // Only this episode failed: the other downloads go on, as after any failed download.
            logcat(LogPriority.ERROR, e)
            fail(download, e.failureReason(), emptyList())
            notifier.onError(e.message, download.episode.name, download.anime.title, download.anime.id)
        }
        if (download.automatic) notifyAutomaticDownloadsIfDone()
    }

    /**
     * Destroys the downloader subscriptions.
     */
    private fun cancelDownloaderJob() {
        downloaderJob?.cancel()
        downloaderJob = null
    }

    /**
     * Creates a download object for every episode and adds them to the downloads queue.
     *
     * @param anime the anime of the episodes to download.
     * @param episodes the list of episodes to download.
     * @param autoStart whether to start the downloader after enqueing the episodes.
     * @param automatic whether the library update queued them, see [AnimeDownload.automatic].
     * @param videoLabel how [video] is shown in the queue, see [videoLabel].
     * @param priority where to insert them in the queue, or null to add them at the end.
     * @param videoSource the fallback source [video] is from, if any, see [AnimeDownload.videoSource].
     */
    fun queueEpisodes(
        anime: Anime,
        episodes: List<Episode>,
        autoStart: Boolean,
        changeDownloader: Boolean = false,
        video: Video? = null,
        automatic: Boolean = false,
        videoLabel: String? = null,
        priority: AnimeDownloadPriority? = null,
        videoSource: AnimeHttpSource? = null,
    ) {
        if (episodes.isEmpty()) return

        val source = sourceManager.get(anime.source) as? AnimeHttpSource ?: return
        // New episodes held back by the auto-download restrictions can wait for hours, so a queue
        // of only those counts as empty: the downloader isn't running for them. Nor is it for the
        // failed or paused ones, which wait for the user
        val wasEmpty = queueState.value.all { it.automatic || it.failure != null || it.paused }

        val episodesToQueue = episodes.asSequence()
            // Filter out those already downloaded.
            .filter { provider.findEpisodeDir(it.name, it.scanlator, it.url, anime.title, source) == null }
            // Add episodes to queue from the start.
            .sortedByDescending { it.sourceOrder }
            // Filter out those already enqueued.
            .filter { episode -> queueState.value.none { it.episode.id == episode.id } }
            // Create a download for each one.
            .map { episode ->
                AnimeDownload(source, anime, episode, changeDownloader, video, automatic).also {
                    it.videoLabel = videoLabel
                    it.videoSource = videoSource
                }
            }
            .toList()

        if (episodesToQueue.isNotEmpty()) {
            if (priority != null) insertIntoQueue(episodesToQueue, priority) else addAllToQueue(episodesToQueue)

            // Start downloader if needed
            if (autoStart && wasEmpty && !isRunning) {
                val queuedDownloads =
                    queueState.value.count { it: AnimeDownload -> it.source !is UnmeteredSource }
                val maxDownloadsFromSource = queueState.value
                    .groupBy { it.source }
                    .filterKeys { it !is UnmeteredSource }
                    .maxOfOrNull { it.value.size }
                    ?: 0
                // TODO: show warnings in stable
                if (
                    queuedDownloads > DOWNLOADS_QUEUED_WARNING_THRESHOLD ||
                    maxDownloadsFromSource > EPISODES_PER_SOURCE_QUEUE_WARNING_THRESHOLD
                ) {
                    notifier.onWarning(
                        context.stringResource(AYMR.strings.download_queue_size_warning),
                        WARNING_NOTIF_TIMEOUT_MS,
                        NotificationHandler.openUrl(
                            context,
                            AnimeLibraryUpdateNotifier.HELP_WARNING_URL,
                        ),
                    )
                }
                AnimeDownloadJob.start(context)
            }
        }
    }

    /**
     * Download the video associated with download object
     *
     * @param download the episode to be downloaded.
     */
    private suspend fun downloadEpisode(download: AnimeDownload) {
        val animeDir = provider.getAnimeDir(download.anime.title, download.source)

        val availSpace = DiskUtil.getAvailableStorageSpace(animeDir)
        if (isTooLowToDownload(availSpace)) {
            pauseForLowStorage(download, availSpace)
            return
        }

        val episodeDirname = provider.getEpisodeDirName(
            download.episode.name,
            download.episode.scanlator,
            download.episode.url,
        )
        val tmpDir = animeDir.createDirectory(episodeDirname + TMP_DIR_SUFFIX)!!
        tmpDir.keepOneVideo(DiskUtil.buildValidFilename(download.episode.name)) { message ->
            logcat(LogPriority.WARN) { "${download.episode.name}: $message" }
        }

        // A video chosen by the user is tried first, with retries; otherwise, or once it failed,
        // every failed video is skipped on the next pick, so the download moves on to the next
        // hoster, then to the next fallback source. Failures are keyed by source and hoster too
        // because titles like "1080p" repeat.
        val queuedVideoSource = download.videoSource
        val queuedVideo = download.video ?: findChosenVideo(download)
        download.video = queuedVideo
        var canSwitchVideo = queuedVideo == null
        val failedVideos = mutableSetOf<FailedVideo>()
        val sourceFallback = SourceFallback()
        val chosenVideoLabel = queuedVideo?.let { download.videoLabel ?: it.videoTitle }
        download.downloadingVideoLabel = chosenVideoLabel
        fun failedLabels(): List<String> {
            val failedNow = failedVideos.map { it.label(download) }
            return (download.earlierFailedVideos + listOfNotNull(chosenVideoLabel) + failedNow).distinct()
        }
        val skipVideo: (AnimeHttpSource, Hoster, Video) -> Boolean = { source, hoster, video ->
            val candidate = FailedVideo(source, hoster.hosterName, video.videoTitle)
            candidate in failedVideos || candidate.label(download) in download.earlierFailedVideos ||
                (
                    queuedVideo != null && source.id == (queuedVideoSource ?: download.source).id &&
                        isSameVideo(download, queuedVideo, source, hoster, video)
                    )
        }

        try {
            var hosterName = ""
            var currentHoster: Hoster? = null
            suspend fun pickNextVideo(): Boolean {
                val (hoster, video) = pickBestVideo(download, sourceFallback, skipVideo) ?: return false
                hosterName = hoster.hosterName
                currentHoster = hoster
                download.video = video
                download.downloadingVideoLabel = videoLabel(hosterName, video.videoTitle)
                return true
            }
            val chosenVideoMissing = queuedVideo == null && download.videoLabel != null
            if (chosenVideoMissing && !preferences.tryOtherServers.get()) {
                throw Exception(context.stringResource(TLMR.strings.download_video_unresolved))
            }
            if (canSwitchVideo && !pickNextVideo()) {
                throw Exception(context.stringResource(TLMR.strings.no_working_video))
            }
            // A video picked from the episode's list to retry with isn't resolved yet
            if (queuedVideo?.initialized == false) {
                val resolved = withLinkTimeout(LINK_TIMEOUT) {
                    HosterLoader.getResolvedVideo(download.videoHttpSource, queuedVideo)
                }?.takeIf { it.videoUrl.isNotEmpty() }
                if (resolved != null) {
                    download.video = resolved
                } else if (preferences.tryOtherServers.get() && pickNextVideo()) {
                    canSwitchVideo = true
                } else {
                    throw Exception(context.stringResource(TLMR.strings.download_video_unresolved))
                }
            }

            // A server failure isn't retried while another video is left to try; the last
            // video left gets the retries instead, in case the failure was temporary.
            var error = withIOContext {
                getOrDownloadVideoFile(download, tmpDir, retryVideoFailures = !canSwitchVideo)
            }
            // Like afterVideoFailure: another server doesn't fix a local failure such as a full disk
            if (!canSwitchVideo && !isDownloadSuccessful(download, tmpDir) &&
                error?.isVideoFailure() != false && preferences.tryOtherServers.get() && pickNextVideo()
            ) {
                canSwitchVideo = true
                issueLog.add(
                    download,
                    AnimeDownload.Failure(videoFailureReason(error), listOfNotNull(chosenVideoLabel)),
                    AnimeDownloadIssue.Outcome.NEXT_VIDEO,
                )
                logcat(LogPriority.WARN) {
                    "${download.episode.name}: $chosenVideoLabel failed (${error?.message}), " +
                        "trying ${videoLabel(hosterName, download.video!!.videoTitle)}"
                }
                error = withIOContext { getOrDownloadVideoFile(download, tmpDir, retryVideoFailures = false) }
            }
            var lastVideoRetried = false
            // Each server gets one new link before the download moves on: links expire, and a
            // cached one may already be stale when the download starts.
            val refreshedHosters = mutableSetOf<Pair<Long, String>>()
            while (canSwitchVideo && !isDownloadSuccessful(download, tmpDir)) {
                val failedVideo = FailedVideo(download.videoHttpSource, hosterName, download.video!!.videoTitle)
                val freshVideo = currentHoster
                    ?.takeIf { error?.freshLinkMayHelp() == true && preferences.retryWithFreshLink.get() }
                    ?.takeIf { refreshedHosters.add(download.videoHttpSource.id to hosterName) }
                    ?.let { freshVideo(download, it, failedVideo.videoTitle, sourceFallback) }
                if (freshVideo != null) {
                    val failed = failedVideo.label(download)
                    issueLog.add(
                        download,
                        AnimeDownload.Failure(videoFailureReason(error), listOf(failed)),
                        AnimeDownloadIssue.Outcome.RETRIED,
                    )
                    logcat(LogPriority.WARN) {
                        "${download.episode.name}: $failed failed (${error?.message}), retrying it with a fresh link"
                    }
                    download.video = freshVideo
                    error = withIOContext { getOrDownloadVideoFile(download, tmpDir, retryVideoFailures = false) }
                    continue
                }
                failedVideos += failedVideo
                val switched = when (afterVideoFailure(error, lastVideoRetried) { pickNextVideo() }) {
                    AfterVideoFailure.GIVE_UP -> break

                    AfterVideoFailure.NEXT_VIDEO -> true

                    AfterVideoFailure.RETRY_VIDEO -> {
                        lastVideoRetried = true
                        failedVideos -= failedVideo
                        // Picks it again, with its links extracted again
                        if (!pickNextVideo()) break
                        false
                    }
                }
                val failed = failedVideo.label(download)
                issueLog.add(
                    download,
                    AnimeDownload.Failure(videoFailureReason(error), listOf(failed)),
                    if (switched) AnimeDownloadIssue.Outcome.NEXT_VIDEO else AnimeDownloadIssue.Outcome.RETRIED,
                )
                logcat(LogPriority.WARN) {
                    val next = FailedVideo(download.videoHttpSource, hosterName, download.video!!.videoTitle)
                        .label(download)
                    "${download.episode.name}: $failed failed (${error?.message}), " +
                        if (switched) "trying $next" else "retrying it"
                }
                error = withIOContext {
                    getOrDownloadVideoFile(download, tmpDir, retryVideoFailures = !switched)
                }
            }

            if (!isDownloadSuccessful(download, tmpDir)) {
                EpisodeLoader.invalidateCache(context, download.episode, download.source)
                fail(download, videoFailureReason(error), failedLabels())
                return
            }

            val filename = DiskUtil.buildValidFilename("${download.anime.title} - ${download.episode.name}")
            tmpDir.findFile("${filename}_tmp.mkv")?.delete()
            convertVideo(download, tmpDir)
            val episodeDir = finalizeEpisodeDir(animeDir, tmpDir, episodeDirname)
                ?: throw IOException("Failed to move ${tmpDir.name} to $episodeDirname")

            cache.addEpisode(episodeDirname, animeDir, download.anime)

            DiskUtil.createNoMediaFile(episodeDir, context)

            episodeDir.listFiles().orEmpty()
                .filter { "video" in it.type.orEmpty() }
                .minByOrNull { KeptOriginalVideo.isKeptOriginal(it.name) }
                ?.let { saveSourceSegments(download, it.length()) }

            download.videoSource?.let {
                logcat(LogPriority.INFO) { "${download.episode.name}: downloaded from fallback source ${it.name}" }
            }
            download.status = AnimeDownload.State.DOWNLOADED
            // By itself: the episode is finished whether or not this works
            scope.launch { onlineSubtitles.onEpisodeDownloaded(download.anime, download.episode, episodeDir) }
            VideoCacheProxy.clearFinishedEpisodes(context, download.source.id, listOf(download.episode.url))
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            // If the video threw, it will resume here
            logcat(LogPriority.ERROR, error)
            EpisodeLoader.invalidateCache(context, download.episode, download.source)
            fail(download, error.failureReason(), failedLabels())
            notifier.onError(
                error.message,
                download.episode.name,
                download.anime.title,
                download.anime.id,
            )
        } finally {
            // Failed or interrupted (paused, moved, network lost): the next attempt starts from the
            // queued video again, or picks a video with fresh links
            if (download.status != AnimeDownload.State.DOWNLOADED) {
                download.restoreQueuedVideo(queuedVideo, queuedVideoSource)
            }
        }
    }

    private suspend fun convertVideo(download: AnimeDownload, tmpDir: UniFile) {
        val filename = DiskUtil.buildValidFilename(download.episode.name)
        try {
            val converted = withIOContext {
                converter.convert(tmpDir, filename, download.episode.id) { fraction ->
                    val percent = (fraction * 100).toInt()
                    // FFmpeg reports twice a second; the notification only needs whole percents
                    if (download.conversion?.let { (it * 100).toInt() } != percent) {
                        download.conversion = fraction
                        notifier.onProgressChange(download)
                    }
                }
            }
            if (!converted) notifier.onWarning(context.stringResource(TLMR.strings.download_conversion_failed))
        } finally {
            download.conversion = null
        }
    }

    /**
     * Saves the source's opening/ending timestamps of the downloaded video, which the file doesn't
     * carry, so the player can skip them offline. Replaces those of an earlier download.
     */
    private suspend fun saveSourceSegments(download: AnimeDownload, fileSize: Long) {
        val video = download.video ?: return
        val now = System.currentTimeMillis()
        // Without the file's size the segments couldn't be matched to it; still clear the old ones
        val segments = video.timestamps
            .filter { fileSize > 0 && it.end > it.start }
            .mapNotNull { stamp ->
                EpisodeSegment(
                    episodeId = download.episode.id,
                    type = stamp.type.toSegmentType() ?: return@mapNotNull null,
                    source = EpisodeSegment.Source.Source,
                    startMs = (stamp.start * 1000).roundToLong(),
                    endMs = (stamp.end * 1000).roundToLong(),
                    fileSize = fileSize,
                    updatedAt = now,
                )
            }
            .distinctBy { it.type }
        try {
            setEpisodeSegments.await(download.episode.id, EpisodeSegment.Source.Source, segments)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.ERROR, e) { "Failed to save the source's timestamps of ${download.episode.name}" }
        }
    }

    /** Why a video failed with [error], or without one when it left no video file. */
    private fun videoFailureReason(error: Throwable?): String {
        return error?.failureReason() ?: context.stringResource(TLMR.strings.download_no_video_file)
    }

    private fun fail(download: AnimeDownload, reason: String, failedVideos: List<String>) {
        val failure = AnimeDownload.Failure(reason, failedVideos)
        download.fail(failure)
        store.updateStates(listOf(download))
        issueLog.add(download, failure, AnimeDownloadIssue.Outcome.FAILED)
    }

    /**
     * Retries failed [downloads], with [video] (one of the episode's videos, as its hoster listed it)
     * when given, or else with the video they were queued with, if any.
     *
     * @param videoLabel how [video] is shown in the queue, see [videoLabel].
     */
    fun retry(downloads: List<AnimeDownload>, video: Video? = null, videoLabel: String? = null) {
        synchronized(selectionLock) {
            downloads.forEach { it.resetForRetry(video, videoLabel) }
            store.updateStates(downloads)
            selectionChanges.update { it + 1 }
        }
    }

    /** A video that failed, on the anime's own source or a fallback source. */
    private data class FailedVideo(
        val sourceId: Long,
        val sourceName: String,
        val hosterName: String,
        val videoTitle: String,
    ) {
        constructor(source: AnimeHttpSource, hosterName: String, videoTitle: String) :
            this(source.id, source.name, hosterName, videoTitle)

        /** See [videoLabel]; a fallback source's video is shown with that source's name. */
        fun label(download: AnimeDownload): String {
            return videoLabel(hosterName, videoTitle, sourceName.takeIf { sourceId != download.source.id })
        }
    }

    /** How far a download got in finding a source: its own, its own with new links, fallback ones. */
    private class SourceFallback {
        var linksReloaded = false
        val triedSourceIds = mutableSetOf<Long>()

        /** The episode on the fallback source the download is on, if any. */
        var found: CrossSourceFallback.FallbackEpisode? = null

        // Why the anime's own source listed no hosters, if it didn't
        var listError: Exception? = null
    }

    /**
     * Extracts [videoTitle] from [hoster] again, skipping the link cache. Videos that came with the
     * hoster list only get new links by fetching the episode's hosters again.
     *
     * @return null if no new link was found, so the download moves on to the next video instead
     * of failing.
     */
    private suspend fun freshVideo(
        download: AnimeDownload,
        hoster: Hoster,
        videoTitle: String,
        fallback: SourceFallback,
    ): Video? {
        EpisodeLoader.invalidateCache(context, hoster, download.videoHttpSource)
        return try {
            withLinkTimeout(LINK_TIMEOUT) { extractVideo(download, hoster, videoTitle, fallback) }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.WARN, e) {
                "${download.episode.name}: couldn't get a fresh link from ${hoster.hosterName}"
            }
            null
        }
    }

    private suspend fun extractVideo(
        download: AnimeDownload,
        hoster: Hoster,
        videoTitle: String,
        fallback: SourceFallback,
    ): Video? {
        val source = download.videoHttpSource
        val freshHoster = if (hoster.videoList != null) {
            val found = fallback.found
            val hosters = if (found != null) {
                found.episodes.flatMap { EpisodeLoader.getHosters(context, it, source, useCache = false) }
            } else {
                EpisodeLoader.getHosters(context, download.episode, download.anime, source, useCache = false)
            }
            hosters.firstOrNull { it.hosterName == hoster.hosterName } ?: return null
        } else {
            hoster
        }
        val state = EpisodeLoader.loadHosterVideos(context, source, freshHoster, force = true, useCache = false)
        val video = (state as? HosterState.Ready)?.videoList?.firstOrNull { it.videoTitle == videoTitle }
            ?: return null
        return HosterLoader.getResolvedVideo(source, video)?.takeIf { it.videoUrl.isNotEmpty() }
    }

    /**
     * Picks the best video that hasn't failed yet. When none is left on the anime's source, or its
     * hosters can't be listed, its links are loaded again once, without the cache. After that, the
     * episode is looked for on the anime's fallback sources (see [CrossSourceFallback]) and its video
     * is picked from there, setting [AnimeDownload.videoSource].
     *
     * @param skipVideo whether a video of a source, not resolved yet, already failed.
     * @return the video and its hoster, or null if none is left on any source.
     */
    private suspend fun pickBestVideo(
        download: AnimeDownload,
        fallback: SourceFallback,
        skipVideo: (AnimeHttpSource, Hoster, Video) -> Boolean,
    ): Pair<Hoster, Video>? {
        // The video queued with the download may have been from a source of its own
        download.videoSource = fallback.found?.source
        var useCache = true
        while (true) {
            val source = download.videoHttpSource
            val hosters = fallback.found?.hosters ?: listOwnHosters(download, fallback, useCache)
            HosterLoader.getBestHosterVideo(context, source, hosters, useCache, stepTimeout = LINK_TIMEOUT) {
                    hoster,
                    video,
                ->
                skipVideo(source, hoster, video)
            }?.let { return it }

            // What the manual retry from the queue does: a busy site can answer without servers,
            // or the cached links can all be stale, and asking again moments later works.
            if (fallback.found == null && !fallback.linksReloaded &&
                playerPreferences.reloadLinksWhenNoneWork().get()
            ) {
                fallback.linksReloaded = true
                useCache = false
                logcat(LogPriority.WARN) { "${download.episode.name}: no video left, loading its links again" }
                EpisodeLoader.invalidateCache(context, download.episode, source)
                continue
            }
            useCache = true

            fallback.triedSourceIds += source.id
            // Without a way to ask, a source whose entry for the anime is uncertain is skipped
            val found = crossSourceFallback.find(download.anime, download.episode, fallback.triedSourceIds, ask = null)
            if (found == null) {
                // Without another source to try, why the anime's own source listed no hosters
                if (download.videoSource == null) fallback.listError?.let { throw it }
                return null
            }
            logcat(LogPriority.WARN) {
                "${download.episode.name}: no working video on ${source.name}, trying ${found.source.name} " +
                    "('${found.entryTitle}')"
            }
            fallback.triedSourceIds += found.source.id
            fallback.found = found
            download.videoSource = found.source
        }
    }

    /** The hosters of the anime's own source; none if they can't be listed, with why in [fallback]. */
    private suspend fun listOwnHosters(
        download: AnimeDownload,
        fallback: SourceFallback,
        useCache: Boolean,
    ): List<Hoster> {
        val source = download.source
        return try {
            withLinkTimeout(LINK_TIMEOUT) {
                EpisodeLoader.getHosters(context, download.episode, download.anime, source, useCache = useCache)
            }.also { fallback.listError = null }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.WARN, e) { "${download.episode.name}: no hosters on ${source.name}" }
            fallback.listError = e
            emptyList()
        }
    }

    /**
     * Finds the video the user picked for [download] again, with new links, after the app was closed.
     *
     * @return null if none was picked, or if its hoster doesn't offer it now.
     */
    private suspend fun findChosenVideo(download: AnimeDownload): Video? {
        val label = download.videoLabel ?: return null
        return try {
            val hosters = withLinkTimeout(LINK_TIMEOUT) {
                EpisodeLoader.getHosters(
                    context,
                    download.episode,
                    download.anime,
                    download.source,
                    useCache = false,
                )
            }
            HosterLoader.getBestHosterVideo(
                context,
                download.source,
                hosters.filter { canBeFromHoster(label, it.hosterName) },
                useCache = false,
                stepTimeout = LINK_TIMEOUT,
                isExcluded = { hoster, video -> videoLabel(hoster.hosterName, video.videoTitle) != label },
            )?.second
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.WARN, e) { "${download.episode.name}: couldn't find $label again" }
            null
        }
    }

    // Titles may repeat across hosters, so a video without a label is told apart by its link.
    private fun isSameVideo(
        download: AnimeDownload,
        chosen: Video,
        source: AnimeHttpSource,
        hoster: Hoster,
        video: Video,
    ): Boolean {
        val label = download.videoLabel ?: return video.videoUrl.isNotEmpty() && video.videoUrl == chosen.videoUrl
        return FailedVideo(source, hoster.hosterName, video.videoTitle).label(download) == label
    }

    /**
     * Gets the video file if already downloaded, otherwise downloads it
     *
     * @param download the download of the video.
     * @param tmpDir the temporary directory of the download.
     * @param retryVideoFailures whether failures from the video's server are retried too.
     * @return why the download failed, or null if it didn't.
     */
    private suspend fun getOrDownloadVideoFile(
        download: AnimeDownload,
        tmpDir: UniFile,
        retryVideoFailures: Boolean,
    ): Exception? {
        val video = download.video!!

        video.status = Video.State.LOAD_VIDEO

        var progressJob: Job? = null

        // Get filename from download info
        val filename = DiskUtil.buildValidFilename(download.episode.name)

        // Try to find the video file
        val videoFile = tmpDir.finishedVideo(filename)

        try {
            // If the video is already downloaded, do nothing. Otherwise download from network
            val file = when {
                videoFile != null -> videoFile

                else -> {
                    notifier.onProgressChange(download)

                    download.status = AnimeDownload.State.DOWNLOADING
                    download.progress = 0
                    download.transfer = null

                    // If videoFile is not existing then download it
                    if (preferences.useExternalDownloader.get() == download.changeDownloader) {
                        progressJob = scope.launch {
                            while (download.status == AnimeDownload.State.DOWNLOADING) {
                                delay(1000)
                                notifier.onProgressChange(download)
                            }
                        }

                        // Start and set http server if needed
                        if (video.usesHttpServer()) {
                            val port = download.videoHttpSource.createHttpServer()
                                ?.let { SourceServerLeases.acquire(download, it) }
                            download.video = download.video?.copyHttpServer(port ?: 0)
                        }

                        downloadVideo(download, tmpDir, filename, retryVideoFailures)
                    } else {
                        if (download.video!!.usesHttpServer()) {
                            val (success, port) = MainActivity.startHttpServerService(
                                context,
                                download.videoHttpSource.id,
                            )
                            if (!success) throw Exception("Failed to start server")
                            download.video = download.video!!.copyHttpServer(port)
                        }

                        val betterFileName = DiskUtil.buildValidFilename(
                            "${download.anime.title} - ${download.episode.name}",
                        )
                        downloadVideoExternal(
                            video = download.video!!,
                            source = download.videoHttpSource,
                            tmpDir = tmpDir,
                            filename = betterFileName,
                        )
                    }
                }
            }

            video.videoUrl = file.uri.path ?: ""
            download.progress = 100
            video.status = Video.State.READY
            return null
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            video.status = Video.State.ERROR
            notifier.onError(e.message, download.episode.name, download.anime.title, download.anime.id)
            return e
        } finally {
            // Also when the download is cancelled, or the progress loop would keep notifying for it
            SourceServerLeases.release(download)
            progressJob?.cancel()
        }
    }

    /**
     * Define a retry routine in order to accommodate some errors that can be raised
     *
     * @param download the download reference
     * @param tmpDir the directory where placing the file
     * @param filename the name to give to download file
     * @param retryVideoFailures whether failures from the video's server (see [isVideoFailure]) are
     *   retried, rather than left to the caller to try another video.
     */
    private suspend fun downloadVideo(
        download: AnimeDownload,
        tmpDir: UniFile,
        filename: String,
        retryVideoFailures: Boolean,
    ): UniFile {
        return flow {
            tmpDir.findFile("$filename.tmp")?.delete()
            val videoFile = tmpDir.createFile("$filename.tmp")!!
            try {
                if (torrentPreferences.torrServerEnable().get() && isTorrent(download.video)) {
                    torrentDownload(download, tmpDir, videoFile, filename)
                } else {
                    ffmpegDownload(download, tmpDir, videoFile, filename)
                }
            } catch (e: HttpException) {
                if (e.code == 416) {
                    videoFile.delete()
                }
                throw e
            }

            emit(videoFile)
        }
            // Retry 3 times, waiting 2, 4 and 8 seconds between attempts.
            .retryWhen { cause, attempt ->
                if (attempt < 3 && (retryVideoFailures || !cause.isVideoFailure())) {
                    delay((2L shl attempt.toInt()) * 1000)
                    true
                } else {
                    false
                }
            }
            .flowOn(Dispatchers.IO)
            .first()
    }

    private fun isTorrent(video: Video?): Boolean {
        val url = video?.videoUrl ?: return false
        return url.startsWith("magnet") || url.endsWith(".torrent") || url.startsWith(torrentServerApi.hostUrl)
    }

    private suspend fun torrentDownload(
        download: AnimeDownload,
        tmpDir: UniFile,
        videoFile: UniFile,
        filename: String,
    ) {
        val video = download.video!!
        TorrentServerService.start(context)
        val isServerLink = video.videoUrl.startsWith(torrentServerApi.hostUrl)
        if (isServerLink) {
            val hash = video.videoUrl.substringAfter("link=").substringBefore("&")
            val index = video.videoUrl.substringAfter("index=").substringBefore("&").toInt()
            val magnet = "magnet:?xt=urn:btih:$hash&index=$index"
            video.videoUrl = magnet
        }
        val currentTorrent = torrentServerApi.addTorrent(video.videoUrl, video.videoTitle, "", "", false)
        var index = 0
        if (video.videoUrl.contains("index=")) {
            index = try {
                video.videoUrl.substringAfter("index=")
                    .substringBefore("&").toInt()
            } catch (_: Exception) {
                0
            }
        }
        val fileIndex = if (isServerLink) {
            TorrentFileIndex.ServerId(index)
        } else {
            TorrentFileIndex.OriginalOrder(index)
        }
        val torrentUrl = torrentServerUtils.getTorrentPlayLink(currentTorrent, fileIndex, video.videoTitle)
        video.videoUrl = torrentUrl
        ffmpegDownload(download, tmpDir, videoFile, filename)
    }

    // ffmpeg is always on safe mode
    private suspend fun ffmpegDownload(
        download: AnimeDownload,
        tmpDir: UniFile,
        videoFile: UniFile,
        filename: String,
    ) {
        val video = download.video!!
        val source = download.videoHttpSource
        val client = source.client.newBuilder().addInterceptor(speedLimiter).build()
        val parts = openPartStore(download)
        val relay = DownloadStreamRelay(client, video.headers ?: source.headers, parts).open()
        try {
            ffmpegDownload(download, tmpDir, videoFile, filename, relay, parts)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            // Not the network: the parts themselves can be what FFmpeg couldn't read
            if (relay.failure == null && (e is FFmpegFailedException || e is IncompleteVideoException)) parts?.clear()
            // FFmpeg's error is a consequence of the request the relay gave up on.
            throw relay.failure ?: e
        } finally {
            relay.stop()
        }
    }

    private fun openPartStore(download: AnimeDownload): DownloadPartStore? {
        val dir = ffmpegOutputCache.partsDir(download.episode.id)
        val video = download.downloadingVideoLabel
        if (video == null || !preferences.resumeInterruptedDownloads.get()) {
            dir.deleteRecursively()
            return null
        }
        return try {
            DownloadPartStore(dir, video)
        } catch (e: IOException) {
            logcat(LogPriority.WARN, e) { "${download.episode.name}: its parts can't be kept" }
            null
        }
    }

    /** Downloads with FFmpeg, which reads the video's network inputs through [relay]. */
    private suspend fun ffmpegDownload(
        download: AnimeDownload,
        tmpDir: UniFile,
        videoFile: UniFile,
        filename: String,
        relay: DownloadStreamRelay,
        parts: DownloadPartStore?,
    ) {
        val video = download.video!!
        // A new attempt (a retry, another video) reports from the start again
        download.transfer = null

        val isSaf = videoFile.uri.scheme == "content"
        val outputCache = if (isSaf) ffmpegOutputCache else null
        outputCache?.finishedFile(download.episode.id)?.let { cachedVideo ->
            logcat(LogPriority.INFO) { "${download.episode.name}: saving the video an earlier attempt downloaded" }
            saveVideo(tmpDir, videoFile, filename, cachedVideo)
            return
        }
        val localTmpFile = outputCache?.partialFile(download.episode.id)

        val ffmpegFilename = { localTmpFile?.absolutePath ?: videoFile.toFFmpegString(context, "rw") }

        FFmpegKitConfig.setLogRedirectionStrategy(LogRedirectionStrategy.ALWAYS_PRINT_LOGS)
        val ffprobeCommand = { file: String, ffprobeHeaders: String? ->
            FFmpegKitConfig.parseArguments(
                "${ffprobeHeaders?.plus(" ") ?: ""}-v quiet -show_entries " +
                    "format=duration -of default=noprint_wrappers=1:nokey=1 \"$file\"",
            )
        }

        var duration = 0L

        val logCallback = LogCallback { log ->
            if (log.level <= Level.AV_LOG_WARNING) {
                log.message?.let {
                    logcat(LogPriority.ERROR) { it }
                }
            }
        }

        val probeOutput = try {
            HlsSegmentNames.probe { inputOptions ->
                val probeCommand = "${SourceProbe.FFPROBE_ARGS} $inputOptions \"${relay.relayUrl(video.videoUrl)}\""
                runFFprobe(context.cacheDir, FFmpegKitConfig.parseArguments(probeCommand))
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.WARN) { "${download.episode.name}: ffprobe failed: ${e.message}" }
            // The probe runs quietly, so it has no reason to give
            throw FFmpegFailedException(context.stringResource(TLMR.strings.download_video_unreadable))
        }
        val probe = SourceProbe.parse(probeOutput)
        duration = probe.durationSeconds?.toLong() ?: 0L
        relay.clearFailure()
        relay.readAhead = preferences.downloadReadAhead.get() && speedLimiter.allowsReadAhead
        if (preferences.saveMp4Directly.get() && canSaveDirectly(video, probe)) {
            val size = relay.fileSize(video.videoUrl)
            if (size != null && size >= MIN_VIDEO_SIZE) {
                saveDirectly(download, tmpDir, videoFile, filename, relay, parts, size, duration)
                return
            }
        }
        val frameRate = probe.videoFrameRate
        val hlsAudioUrls = video.audioTracks.map { it.url }.filter { isHlsInput(relay.relayUrl(it)) }.toSet()
        val ffmpegOptions = getFFmpegOptions(video, relay, ffmpegFilename(), probe, hlsAudioUrls)

        // FFmpeg keeps running while a source stalls (reconnects retry, HLS skips failing segments),
        // so an attempt that writes nothing for STALL_TIMEOUT fails and is retried instead of holding
        // the download queue indefinitely.
        withProgressTimeout(STALL_TIMEOUT) { onProgress ->
            var lastTime = 0.0
            var lastSize = 0L
            val statCallback = StatisticsCallback { s ->
                if (s.time > lastTime || s.size > lastSize) onProgress()
                lastTime = maxOf(lastTime, s.time)
                lastSize = maxOf(lastSize, s.size)

                val mediaMs = downloadedMediaMs(s.videoFrameNumber, frameRate, s.time)
                val outTime = mediaMs / 1000
                if (duration != 0L && outTime > 0) {
                    download.progress = (100 * outTime / duration).toInt().coerceAtMost(100)
                }
                download.transfer = AnimeDownload.Transfer(
                    atMs = SystemClock.elapsedRealtime(),
                    // Negative before the first output packet is written
                    bytes = s.size.coerceAtLeast(0),
                    totalBytes = null,
                    mediaMs = mediaMs,
                    durationMs = duration.takeIf { it > 0 }?.let { it * 1000 },
                )
            }

            suspendCancellableCoroutine { continuation ->
                val session = FFmpegKit.executeWithArgumentsAsync(
                    ffmpegOptions,
                    {
                        val relayFailure = relay.failure
                        if (relayFailure != null) {
                            // The file has a gap where the relay gave up; don't copy or keep it.
                            localTmpFile?.delete()
                            continuation.resumeWithException(relayFailure)
                        } else if (it.getReturnCode()?.isValueSuccess() == true) {
                            continuation.resume(it)
                        } else {
                            localTmpFile?.delete()
                            continuation.resumeWithException(FFmpegFailedException(it.failureReason()))
                        }
                    },
                    logCallback,
                    statCallback,
                )
                // FFmpeg skips a segment the relay gave up on and keeps going, so stop it instead of
                // downloading the rest of an episode that will be thrown away.
                relay.onFailure = { session.cancel() }
                continuation.invokeOnCancellation {
                    session.cancel()
                    localTmpFile?.delete()
                }
            }
        }

        relay.failure?.let {
            localTmpFile?.delete()
            tmpDir.findFile("$filename.tmp")?.delete()
            throw it
        }

        // ffmpeg skips HLS segments it can't fetch and still exits successfully, so a hoster that
        // rejects them leaves a short or empty file. The size depends on quality and container,
        // so the duration of the result is compared against the source instead.
        val output = tmpDir.findFile("$filename.tmp")
        fun deleteOutput() {
            localTmpFile?.delete()
            output?.delete()
        }
        if ((localTmpFile?.length() ?: output?.length() ?: 0L) < MIN_VIDEO_SIZE) {
            deleteOutput()
            throw IncompleteVideoException("Downloaded video is empty")
        }
        if (duration > 0) {
            val downloadedDuration = try {
                val outputPath = localTmpFile?.absolutePath ?: output!!.uri.toFFmpegString(context)
                getDuration(ffprobeCommand(outputPath, null))
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                null
            }
            if (downloadedDuration != null && downloadedDuration < duration * MIN_DURATION_RATIO) {
                deleteOutput()
                throw IncompleteVideoException("Downloaded video is incomplete")
            }
        }
        // Before the video is copied, which needs the space
        parts?.clear()
        saveVideo(tmpDir, videoFile, filename, outputCache?.finish(download.episode.id))
    }

    /** Downloads the MP4 of [size] bytes as it is, without FFmpeg (see [canSaveDirectly]). */
    private suspend fun saveDirectly(
        download: AnimeDownload,
        tmpDir: UniFile,
        videoFile: UniFile,
        filename: String,
        relay: DownloadStreamRelay,
        parts: DownloadPartStore?,
        size: Long,
        durationSeconds: Long,
    ) {
        val episodeId = download.episode.id
        val file = parts?.videoFile(size) ?: ffmpegOutputCache.partialFile(episodeId).also { it.delete() }
        withProgressTimeout(STALL_TIMEOUT) { onProgress ->
            var reportedAt = 0L
            runInterruptible(Dispatchers.IO) {
                relay.downloadFile(download.video!!.videoUrl, size, file) { bytes ->
                    onProgress()
                    val now = SystemClock.elapsedRealtime()
                    if (now - reportedAt >= PROGRESS_INTERVAL_MS || bytes == size) {
                        reportedAt = now
                        download.progress = (100 * bytes / size).toInt()
                        download.transfer = AnimeDownload.Transfer(
                            atMs = now,
                            bytes = bytes,
                            totalBytes = size,
                            mediaMs = durationSeconds * 1000 * bytes / size,
                            durationMs = durationSeconds.takeIf { it > 0 }?.let { it * 1000 },
                        )
                    }
                }
            }
        }
        // Until it is saved the file stays, so a failed copy doesn't download it again
        saveVideo(tmpDir, videoFile, filename, file, extension = "mp4")
        parts?.clear()
    }

    /**
     * Saves the downloaded video as [filename].[extension] in [tmpDir]. When it was written to [cachedVideo]
     * (see [FFmpegOutputCache]), it is copied into [videoFile] first. If that fails, [cachedVideo] is
     * kept, so the next attempt only copies it again instead of downloading the episode again.
     */
    private fun saveVideo(
        tmpDir: UniFile,
        videoFile: UniFile,
        filename: String,
        cachedVideo: File?,
        extension: String = "mkv",
    ) {
        cachedVideo?.inputStream()?.buffered()?.use { input ->
            videoFile.openOutputStream().buffered().use { output -> input.copyTo(output) }
        }
        val output = tmpDir.findFile("$filename.tmp")
        output?.renameToOrCopy("$filename.$extension")
            ?: throw IOException("Failed to move ${output?.name} to $filename.$extension")
        cachedVideo?.delete()
    }

    /**
     * @param probe what ffprobe found about the source: whether it is HLS and which variant to
     *   download, if any (otherwise all video and audio of the input).
     * @param hlsAudioUrls the audio tracks that ffprobe found to be HLS.
     */
    private fun getFFmpegOptions(
        video: Video,
        relay: DownloadStreamRelay,
        ffmpegFilename: String,
        probe: SourceProbe,
        hlsAudioUrls: Set<String>,
    ): Array<String> {
        // Subtitle tracks aren't probed
        fun formatInputs(tracks: List<Track>) = tracks.joinToString(" ", postfix = " ") {
            val isHls = it.url in hlsAudioUrls || ".m3u8" in it.url
            "${HlsSegmentNames.inputOptions(isHls)} -i \"${relay.relayUrl(it.url)}\"".trimStart()
        }

        fun formatMaps(tracks: List<Track>, type: String, offset: Int = 0) = tracks.indices.joinToString(" ") {
            "-map ${it + 1 + offset}:$type"
        }

        fun formatMetadata(tracks: List<Track>, type: String) = tracks.mapIndexed { i, track ->
            "-metadata:s:$type:$i \"title=${track.lang}\""
        }.joinToString(" ")

        val subtitleInputs = formatInputs(video.subtitleTracks)
        val subtitleMaps = formatMaps(video.subtitleTracks, "s")
        val subtitleMetadata = formatMetadata(video.subtitleTracks, "s")

        val audioInputs = formatInputs(video.audioTracks)
        val audioMaps = formatMaps(video.audioTracks, "a", video.subtitleTracks.size)
        val audioMetadata = formatMetadata(video.audioTracks, "a")

        val sourceStreamOptions = video.ffmpegStreamArgs.joinToString(" ") { (key, value) ->
            "-$key \"$value\""
        }
        val sourceVideoOptions = video.ffmpegVideoArgs.joinToString(" ") { (key, value) ->
            "-$key \"$value\""
        }

        val videoInput = buildList {
            add(sourceStreamOptions)
            add(HlsSegmentNames.inputOptions(probe.isHls))
            add("-i")
            add("\"${relay.relayUrl(video.videoUrl)}\"")
        }.filter(String::isNotBlank).joinToString(" ")

        val videoSource = probe.variantProgramId?.let { "0:p:$it" } ?: "0"
        val command = listOf(
            TIMESTAMP_JUMP_OPTIONS,
            videoInput, subtitleInputs, audioInputs,
            "-map $videoSource:v", audioMaps, "-map $videoSource:a?", subtitleMaps, "-map 0:s? -map 0:t?",
            "-f matroska -c:a copy -c:v copy -c:s copy", INTERLEAVE_OPTIONS,
            subtitleMetadata, audioMetadata, sourceVideoOptions,
            "\"$ffmpegFilename\" -y",
        )
            .filter(String::isNotBlank)
            .joinToString(" ")

        return FFmpegKitConfig.parseArguments(command)
    }

    /**
     * Whether ffprobe reads [url] as HLS. Hosts serve playlists named like text files (EarnVids'
     * audio is `index-...-a1.txt`), so the URL alone doesn't tell. A failed probe counts as not HLS.
     */
    private suspend fun isHlsInput(url: String): Boolean {
        return try {
            val formatName = HlsSegmentNames.probe { inputOptions ->
                val command = "-v quiet $inputOptions -show_entries format=format_name " +
                    "-of default=noprint_wrappers=1:nokey=1 \"$url\""
                runFFprobe(context.cacheDir, FFmpegKitConfig.parseArguments(command))
            }
            formatName.trim() == "hls"
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            false
        }
    }

    private suspend fun getDuration(ffprobeCommand: Array<String>): Float? {
        return runFFprobe(context.cacheDir, ffprobeCommand).toFloatOrNull()
    }

    /**
     * The first error FFmpeg logged, which is usually the cause (e.g. "Server returned 403 Forbidden"),
     * or the return code if it logged none. It logs none once the player has taken over FFmpeg's log
     * callback (see [runFFprobe]), so the common return codes are explained too.
     */
    private fun FFmpegSession.failureReason(): String {
        val returnCode = getReturnCode()
        return getAllLogs()
            .filter { it.level <= Level.AV_LOG_ERROR }
            .firstNotNullOfOrNull { it.message?.trim()?.takeIf(String::isNotEmpty) }
            ?: returnCode?.let { ffmpegExitCodeText(it.value) }?.let { "exit code $returnCode ($it)" }
            ?: "exit code $returnCode"
    }

    private fun stopHttpServer(download: AnimeDownload) {
        val server = download.source.server ?: return
        if (server.isRunning()) {
            server.stop()
        }
    }

    /**
     * Returns the observable which downloads the video with an external downloader.
     *
     * @param video the video to download.
     * @param source the source of the video.
     * @param tmpDir the temporary directory of the download.
     * @param filename the filename of the video.
     */
    private suspend fun downloadVideoExternal(
        video: Video,
        source: AnimeHttpSource,
        tmpDir: UniFile,
        filename: String,
    ): UniFile {
        try {
            val file = tmpDir.createFile("${filename}_tmp.mkv")!!
            withUIContext {
                context.copyToClipboard("Episode download location", tmpDir.filePath!!.substringBeforeLast("_tmp"))
            }

            // TODO: support other file formats!!
            // start download with intent
            val pm = context.packageManager
            val pkgName = preferences.externalDownloaderSelection.get()
            val intent: Intent
            if (pkgName.isNotEmpty()) {
                intent = pm.getLaunchIntentForPackage(pkgName) ?: throw Exception(
                    "Launch intent not found",
                )
                when {
                    // 1DM
                    pkgName.startsWith("idm.internet.download.manager") -> {
                        val headers = (video.headers ?: source.headers).toMap()
                        val bundle = Bundle()
                        for ((key, value) in headers) {
                            bundle.putString(key, value)
                        }

                        intent.apply {
                            component = ComponentName(
                                pkgName,
                                "idm.internet.download.manager.Downloader",
                            )
                            action = Intent.ACTION_VIEW
                            data = video.videoUrl.toUri()

                            putExtra("extra_filename", "$filename.mkv")
                            putExtra("extra_headers", bundle)
                        }
                    }

                    // ADM
                    pkgName.startsWith("com.dv.adm") -> {
                        val headers = (video.headers ?: source.headers).toList()
                        val bundle = Bundle()
                        headers.forEach { a ->
                            bundle.putString(
                                a.first,
                                a.second.replace("http", "h_ttp"),
                            )
                        }

                        intent.apply {
                            component = ComponentName(pkgName, "$pkgName.AEditor")
                            action = Intent.ACTION_VIEW
                            putExtra(
                                "com.dv.get.ACTION_LIST_ADD",
                                "${video.videoUrl.toUri()}<info>$filename.mkv",
                            )
                            putExtra(
                                "com.dv.get.ACTION_LIST_PATH",
                                tmpDir.filePath!!.substringBeforeLast("_"),
                            )
                            putExtra("android.media.intent.extra.HTTP_HEADERS", bundle)
                        }
                        file.delete()
                        tmpDir.delete()
                        queueState.value.find { anime -> anime.video == video }?.let { download ->
                            download.status = AnimeDownload.State.DOWNLOADED
                            // Delete successful downloads from queue
                            if (download.status == AnimeDownload.State.DOWNLOADED) {
                                // Remove downloaded episode from queue
                                removeFromQueue(download)
                            }
                            if (areAllAnimeDownloadsFinished()) {
                                stop()
                            }
                        }
                    }
                }
            } else {
                intent = Intent(Intent.ACTION_VIEW).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    setDataAndType(video.videoUrl.toUri(), "video/*")
                    putExtra("extra_filename", filename)
                }
            }
            context.startActivity(intent)
            return file
        } catch (e: Exception) {
            tmpDir.findFile("${filename}_tmp.mkv")?.delete()
            throw e
        }
    }

    /**
     * Checks if the download was successful.
     *
     * @param download the download to check.
     * @param tmpDir the directory where the download is currently stored.
     */
    private fun isDownloadSuccessful(
        download: AnimeDownload,
        tmpDir: UniFile,
    ): Boolean {
        return tmpDir.hasSingleFinishedVideo()
    }

    /**
     * Returns true if all the queued downloads are in DOWNLOADED or ERROR state, or paused.
     */
    private fun areAllAnimeDownloadsFinished(): Boolean {
        return queueState.value.none(::isPending)
    }

    private fun addAllToQueue(downloads: List<AnimeDownload>) {
        _queueState.update {
            downloads.forEach { download ->
                if (download.failure == null) download.status = AnimeDownload.State.QUEUE
            }
            store.addAll(downloads)
            it + downloads
        }
    }

    private fun insertIntoQueue(downloads: List<AnimeDownload>, priority: AnimeDownloadPriority) {
        _queueState.update { queue ->
            downloads.forEach { download ->
                download.status = AnimeDownload.State.QUEUE
            }
            val newQueue = priority.insert(
                queue = queue,
                added = downloads,
                item = { AnimeDownloadPriority.Item(it.anime.id, it.episode.id) },
                isDownloading = { it.status == AnimeDownload.State.DOWNLOADING },
            )
            // Rewritten so that a restored queue keeps the new order
            store.replaceAll(newQueue)
            newQueue
        }
    }

    private fun removeFromQueue(download: AnimeDownload) {
        _queueState.update {
            store.remove(download)
            if (download.status == AnimeDownload.State.DOWNLOADING || download.status == AnimeDownload.State.QUEUE) {
                download.status = AnimeDownload.State.NOT_DOWNLOADED
            }
            it - download
        }
    }

    private inline fun removeFromQueueIf(predicate: (AnimeDownload) -> Boolean) {
        var removed = emptyList<AnimeDownload>()
        _queueState.update { queue ->
            val downloads = queue.filter { predicate(it) }
            removed = downloads
            store.removeAll(downloads)
            downloads.forEach { download ->
                if (download.status == AnimeDownload.State.DOWNLOADING ||
                    download.status == AnimeDownload.State.QUEUE
                ) {
                    download.status = AnimeDownload.State.NOT_DOWNLOADED
                }
            }
            queue - downloads.toSet()
        }
        // A video kept for the next attempt is not wanted any more, and must not be used if the
        // episode is queued again, e.g. with another video
        removed.forEach { ffmpegOutputCache.delete(it.episode.id) }
    }

    fun removeFromQueue(episodes: List<Episode>) {
        val episodeIds = episodes.map { it.id }
        removeFromQueueIf { it.episode.id in episodeIds }
        notifyAutomaticDownloadsIfDone()
    }

    fun removeFromQueue(anime: Anime) {
        removeFromQueueIf { it.anime.id == anime.id }
        notifyAutomaticDownloadsIfDone()
    }

    /**
     * Shows which new episodes downloaded once none of those the library update queued is left to
     * download (the others failed, or were removed from the queue).
     */
    private fun notifyAutomaticDownloadsIfDone() {
        val downloaded = synchronized(automaticDownloaded) {
            if (automaticDownloaded.isEmpty() || pendingDownloads().any { it.automatic }) return
            automaticDownloaded.toList().also { automaticDownloaded.clear() }
        }
        notifier.onAutomaticDownloadsFinished(downloaded)
    }

    private fun internalClearQueue() {
        _queueState.update {
            it.forEach { download ->
                if (download.status == AnimeDownload.State.DOWNLOADING ||
                    download.status == AnimeDownload.State.QUEUE
                ) {
                    download.status = AnimeDownload.State.NOT_DOWNLOADED
                }
            }
            store.clear()
            emptyList()
        }
    }

    /**
     * Replaces the queue with [downloads], e.g. reordered or with some removed. The downloader isn't
     * paused: the selection of active downloads follows the queue, so only the downloads that leave
     * it or lose their slot to a download moved ahead of them are stopped, and the others keep going.
     */
    fun updateQueue(downloads: List<AnimeDownload>) {
        if (queueState.value == downloads) return

        if (downloads.isEmpty()) {
            clearQueue()
            stop()
            return
        }

        _queueState.update { queue ->
            val kept = downloads.toSet()
            val queued = queue.toSet()
            queue.filter { it !in kept }.forEach { download ->
                if (download.status == AnimeDownload.State.DOWNLOADING ||
                    download.status == AnimeDownload.State.QUEUE
                ) {
                    download.status = AnimeDownload.State.NOT_DOWNLOADED
                }
            }
            downloads.filter { it !in queued && it.failure == null }.forEach { it.status = AnimeDownload.State.QUEUE }
            store.clear()
            store.addAll(downloads)
            downloads
        }
    }

    companion object {
        const val TMP_DIR_SUFFIX = "_tmp"
        const val WARNING_NOTIF_TIMEOUT_MS = 30_000L
        const val EPISODES_PER_SOURCE_QUEUE_WARNING_THRESHOLD = 10
        private const val DOWNLOADS_QUEUED_WARNING_THRESHOLD = 20

        /** How long a usable network must stay before held downloads are resumed. */
        private val NETWORK_RESUME_DELAY = 5.seconds
    }
}

/**
 * The downloads that run concurrently: the first runnable download of each source, in queue order,
 * for at most [slots] sources (at least one). One download per source keeps the load on each host
 * low; [slots], the "Maximum downloads" preference, bounds the total.
 *
 * @param anySource fills the slots with the first runnable downloads in the queue, whatever
 * their source or anime.
 */
internal fun <T> selectConcurrentDownloads(
    queue: List<T>,
    slots: Int,
    isRunnable: (T) -> Boolean,
    source: (T) -> Any,
    anySource: Boolean,
): List<T> =
    queue.asSequence()
        .filter(isRunnable)
        .let { runnable -> if (anySource) runnable else runnable.distinctBy(source) }
        .take(slots.coerceAtLeast(1))
        .toList()

private data class DownloadSelection<Q, H>(
    val queue: Q,
    val holds: H,
    val slots: Int,
    val anySource: Boolean,
)

/**
 * Whether [availableSpace] bytes free are too few to start a download. An unknown free space (-1)
 * doesn't stop the downloads.
 */
internal fun isTooLowToDownload(availableSpace: Long): Boolean = availableSpace in 0..<MIN_DISK_SPACE

// Arbitrary minimum required space to start a download: 200 MB
internal const val MIN_DISK_SPACE = 200L * 1024 * 1024
private const val MIN_VIDEO_SIZE = 512L * 1024
private const val MIN_DURATION_RATIO = 0.9f
private const val PROGRESS_INTERVAL_MS = 500L

/**
 * How far an FFmpeg download got, in milliseconds of video.
 *
 * FFmpeg's [ffmpegTimeMs] is that of the output stream that got furthest, and a subtitle track whose
 * first cue is late in the episode gets there right away. With the video's [frameRate] known, the
 * [videoFrames] written tell how far the video is. FFmpegKit reports negative values before the
 * first output packet is written.
 */
internal fun downloadedMediaMs(videoFrames: Int, frameRate: Double?, ffmpegTimeMs: Double): Long {
    val ms = if (frameRate != null && videoFrames > 0) videoFrames * 1000 / frameRate else ffmpegTimeMs
    return ms.toLong().coerceAtLeast(0)
}

/**
 * Whether this episode directory holds exactly one finished video. A `.tmp` file is a download that
 * has not finished, or one whose last attempt failed, and must not be finalized as the episode.
 */
internal fun UniFile.hasSingleFinishedVideo(): Boolean {
    val finished = listFiles().orEmpty().filter { it.extension != "tmp" }
    return finished.filterNot { KeptOriginalVideo.isKeptOriginal(it.name) }.ifEmpty { finished }.size == 1
}

/**
 * The video of [filename] an earlier attempt finished in this episode directory: as downloaded, or
 * already converted when the attempt stopped before the directory was finalized.
 */
internal fun UniFile.finishedVideo(filename: String): UniFile? {
    return listFiles().orEmpty().firstOrNull {
        it.name.orEmpty().startsWith("$filename.mkv") || it.name == "$filename.mp4"
    }
}

/**
 * Leaves this episode directory with one copy of [filename]'s video, named [filename].mkv, so that
 * the episode can be finished without downloading it again. Two jobs downloading the same episode at
 * once left "[filename].mkv" and "[filename] (1).mkv", and every later attempt failed because the
 * directory didn't hold a single video. Each copy was renamed from `.tmp` only once complete, so any
 * of them is the whole episode: [filename].mkv is kept, else the largest, which is then renamed to
 * [filename].mkv, the name the downloader looks for when reusing a finished video.
 *
 * @param log called with what was removed or renamed.
 */
internal fun UniFile.keepOneVideo(filename: String, log: (String) -> Unit = {}) {
    val videoName = "$filename.mkv"
    val copyName = Regex("""${Regex.escape(filename)}( \(\d+\))?\.mkv""")
    val copies = listFiles().orEmpty().filter { it.isFile && copyName.matches(it.name.orEmpty()) }
    val kept = copies.firstOrNull { it.name == videoName } ?: copies.maxByOrNull { it.length() } ?: return
    copies.filter { it != kept }.forEach { copy ->
        val name = copy.name
        if (copy.delete()) log("removed $name, a second copy of the video")
    }
    if (kept.name != videoName) {
        val name = kept.name
        if (kept.renameToOrCopy(videoName) != null) log("renamed $name to $videoName")
    }
}

/**
 * Moves the finished temporary episode directory [tmpDir] to [dirname] in [animeDir], copying it
 * where the document provider rejects renames (see [renameToOrCopy]).
 *
 * A move that failed halfway, for example a copy that failed and could not be cleaned up, leaves a
 * [dirname] behind, and every retry would then fail on it. [tmpDir] holds the finished video, so it
 * replaces that directory.
 *
 * @return the episode directory, or null if it could not be moved; [tmpDir] is then kept.
 */
internal fun finalizeEpisodeDir(animeDir: UniFile, tmpDir: UniFile, dirname: String): UniFile? {
    animeDir.findFile(dirname)?.let { leftover ->
        if (!leftover.delete()) return null
    }
    return tmpDir.renameToOrCopy(dirname)
}

// An FFmpeg attempt that makes no progress for this long fails and is retried.
private val STALL_TIMEOUT = 3.minutes

// Extracting a hoster's videos can take a while (WebView, several requests), so this only
// catches extractors that hang
private val LINK_TIMEOUT = 2.minutes

// FFmpeg treats a timestamp jump over 10 s on an HLS input as a discontinuity and shifts the stream.
// fMP4 segments carry a whole segment of video before its audio, so segments longer than that
// (zilla-networks has 19 s ones) looked like jumps and left the audio seconds out of sync.
private const val TIMESTAMP_JUMP_OPTIONS = "-dts_delta_threshold 60"

// The muxer waits up to 10 s of video for the other streams. With those same segments it started
// writing before it had seen the audio, whose first packets are before 0, and gave them times that go
// back. Chromecasts never start such a file. The value is in microseconds.
private const val INTERLEAVE_OPTIONS = "-max_interleave_delta 60000000"
