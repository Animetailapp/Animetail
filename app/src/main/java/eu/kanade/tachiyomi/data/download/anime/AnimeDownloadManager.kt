package eu.kanade.tachiyomi.data.download.anime

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.util.size
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import logcat.LogPriority
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.storage.extension
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.history.anime.interactor.GetNextEpisodes
import tachiyomi.domain.history.anime.repository.AnimeHistoryRepository
import tachiyomi.domain.items.episode.interactor.GetEpisode
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.domain.storage.service.StorageManager
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.source.local.entries.anime.LocalAnimeSource
import tachiyomi.source.local.io.ArchiveAnime
import tachiyomi.source.local.io.anime.LocalAnimeSourceFileSystem

/**
 * This class is used to manage episode downloads in the application. It must be instantiated once
 * and retrieved through dependency injection. You can use this class to queue new episodes or query
 * downloaded episodes.
 */
@Inject
@SingleIn(AppScope::class)
class AnimeDownloadManager(
    private val context: Context,
    private val storageManager: StorageManager,
    private val provider: AnimeDownloadProvider,
    private val cache: AnimeDownloadCache,
    private val getCategories: GetAnimeCategories,
    private val getAnime: GetAnime,
    private val getEpisode: GetEpisode,
    private val sourceManager: AnimeSourceManager,
    private val downloadPreferences: DownloadPreferences,
    private val downloader: AnimeDownloader,
    private val pendingDeleter: AnimeDownloadPendingDeleter,
    private val historyRepository: AnimeHistoryRepository,
    private val getNextEpisodes: GetNextEpisodes,
) {

    private val scope = CoroutineScope(Dispatchers.IO)

    val isRunning: Boolean
        get() = downloader.isRunning

    val queueState
        get() = downloader.queueState

    // For use by DownloadService only
    suspend fun awaitQueueRestored() = downloader.awaitQueueRestored()

    fun downloaderStart() = downloader.start()
    fun downloaderStop(reason: String? = null) = downloader.stop(reason)
    fun downloaderSetHolds(holds: AnimeDownloadConditions.Holds) = downloader.setHolds(holds)
    fun pendingDownloads() = downloader.pendingDownloads()

    val isDownloaderRunning
        get() = AnimeDownloadJob.isRunningFlow(context)

    /**
     * Tells the downloader to begin downloads.
     */
    fun startDownloads() {
        if (downloader.isRunning) return

        if (AnimeDownloadJob.isRunning(context)) {
            downloader.start()
        } else {
            AnimeDownloadJob.start(context)
        }
    }

    /**
     * Retries failed [downloads] and starts the downloader if needed.
     *
     * @param video one of the episode's other videos, as its hoster listed it, to retry with.
     * @param videoLabel how [video] is shown in the queue.
     */
    fun retryDownloads(downloads: List<AnimeDownload>, video: Video? = null, videoLabel: String? = null) {
        // A download can be removed from the queue while the user picks a video for it
        val queue = queueState.value
        val failed = downloads.filter { it.failure != null && it in queue }
        if (failed.isEmpty()) return
        downloader.retry(failed, video, videoLabel)
        startDownloads()
    }

    /**
     * Retries the queued downloads of [episodeIds] that failed, and starts the downloader for those
     * left in the error state by a pause. Queueing an episode again skips it while it's in the
     * queue, so this is how the episode lists restart a failed download.
     */
    fun retryEpisodeDownloads(episodeIds: Collection<Long>) {
        val ids = episodeIds.toSet()
        downloader.retry(queueState.value.filter { it.episode.id in ids && it.failure != null })
        startDownloads()
    }

    /**
     * Retries every failed download in the queue and starts the downloader.
     */
    fun retryFailedAndStartDownloads() {
        downloader.retry(queueState.value.filter { it.failure != null })
        resumeDownloads()
    }

    /** Starts the queue again. The downloads paused alone stay paused, unless there is nothing else to start. */
    fun resumeDownloads() {
        downloader.resumePausedIfNothingElseToStart()
        startDownloads()
    }

    /** Pauses [download] alone. */
    fun pauseDownload(download: AnimeDownload) = downloader.setPaused(listOf(download), paused = true)

    fun resumeDownload(download: AnimeDownload) {
        downloader.setPaused(listOf(download), paused = false)
        startDownloads()
    }

    /**
     * Tells the downloader to pause downloads.
     */
    fun pauseDownloads() {
        downloader.stop()
    }

    /**
     * Empties the download queue.
     */
    fun clearQueue() {
        downloader.clearQueue()
        downloader.stop()
    }

    /**
     * Returns the download from queue if the episode is queued for download
     * else it will return null which means that the episode is not queued for download
     *
     * @param episodeId the episode to check.
     */
    fun getQueuedDownloadOrNull(episodeId: Long): AnimeDownload? {
        return queueState.value.find { it.episode.id == episodeId }
    }

    suspend fun startDownloadNow(episodeId: Long) {
        val existingDownload = getQueuedDownloadOrNull(episodeId)
        // If not in queue try to start a new download
        val toAdd = existingDownload ?: downloadFromEpisodeId(episodeId) ?: return
        if (existingDownload?.failure != null) downloader.retry(listOf(existingDownload))
        if (existingDownload?.paused == true) downloader.setPaused(listOf(existingDownload), paused = false)
        queueState.value.toMutableList().apply {
            existingDownload?.let { remove(it) }
            add(0, toAdd)
            reorderQueue(this)
        }
        startDownloads()
    }

    private suspend fun downloadFromEpisodeId(episodeId: Long): AnimeDownload? {
        val episode = getEpisode.await(episodeId) ?: return null
        val anime = getAnime.await(episode.animeId) ?: return null
        val source = sourceManager.get(anime.source) as? AnimeHttpSource ?: return null

        return AnimeDownload(source, anime, episode)
    }

    /**
     * Reorders the download queue.
     *
     * @param downloads value to set the download queue to
     */
    fun reorderQueue(downloads: List<AnimeDownload>) {
        downloader.updateQueue(downloads)
    }

    /**
     * Tells the downloader to enqueue the given list of episodes.
     *
     * @param anime the anime of the episodes.
     * @param episodes the list of episodes to enqueue.
     * @param autoStart whether to start the downloader after enqueuing the episodes.
     * @param alt whether to use the alternative downloader
     * @param automatic whether the library update queues them, see [AnimeDownload.automatic].
     * @param videoSource the fallback source [video] is from, if any, see [AnimeDownload.videoSource].
     */
    fun downloadEpisodes(
        anime: Anime,
        episodes: List<Episode>,
        autoStart: Boolean = true,
        alt: Boolean = false,
        video: Video? = null,
        automatic: Boolean = false,
        videoLabel: String? = null,
        videoSource: AnimeHttpSource? = null,
    ) {
        val filteredEpisodes = getEpisodesToDownload(episodes)
        downloader.queueEpisodes(
            anime,
            filteredEpisodes,
            autoStart,
            alt,
            video,
            automatic,
            videoLabel,
            videoSource = videoSource,
        )
    }

    /**
     * Queues episodes the app downloads on the user's behalf, ahead of the backlog when the user is
     * watching the show, see [AnimeDownloadPriority].
     *
     * @param automatic whether the library update queues them, see [AnimeDownload.automatic].
     */
    suspend fun downloadEpisodesByPriority(
        anime: Anime,
        episodes: List<Episode>,
        autoStart: Boolean,
        automatic: Boolean,
    ) {
        val queued = queueState.value.mapTo(HashSet()) { it.episode.id }
        // Download-ahead asks every second while watching: skip the history lookups for nothing new
        val filteredEpisodes = getEpisodesToDownload(episodes).filterNot {
            it.id in queued || isEpisodeDownloaded(it.name, it.scanlator, it.url, anime.title, anime.source)
        }
        if (filteredEpisodes.isEmpty()) return
        val priority = downloadPriority(queueState.value.map { it.anime.id }.toSet() + anime.id)
        downloader.queueEpisodes(anime, filteredEpisodes, autoStart, automatic = automatic, priority = priority)
    }

    private suspend fun downloadPriority(animeIds: Set<Long>): AnimeDownloadPriority {
        val now = System.currentTimeMillis()
        val activity = historyRepository.getHistoryByAnimeIds(animeIds.toList())
            .mapNotNull { (animeId, history) ->
                val last = history.filter { it.seenAt != null }.maxByOrNull { it.seenAt!! } ?: return@mapNotNull null
                val lastWatchedAt = last.seenAt!!.time
                // The next episode only matters for the shows being watched
                val upNext = if (now - lastWatchedAt <= AnimeDownloadPriority.ACTIVE_WINDOW.inWholeMilliseconds) {
                    getNextEpisodes.await(animeId, last.episodeId, onlyUnseen = false).firstOrNull()?.id
                } else {
                    null
                }
                animeId to AnimeDownloadPriority.WatchActivity(lastWatchedAt, upNext)
            }
            .toMap()
        return AnimeDownloadPriority(activity, now)
    }

    /**
     * Tells the downloader to enqueue the given list of downloads at the start of the queue.
     *
     * @param downloads the list of downloads to enqueue.
     */
    fun addDownloadsToStartOfQueue(downloads: List<AnimeDownload>) {
        if (downloads.isEmpty()) return
        queueState.value.toMutableList().apply {
            addAll(0, downloads)
            reorderQueue(this)
        }
        if (!AnimeDownloadJob.isRunning(context)) startDownloads()
    }

    /**
     * Builds the page list of a downloaded episode.
     *
     * @param source the source of the episode.
     * @param anime the anime of the episode.
     * @param episode the downloaded episode.
     * @return an observable containing the list of pages from the episode.
     */
    fun buildVideo(source: AnimeSource, anime: Anime, episode: Episode): Video {
        val episodeDir =
            provider.findEpisodeDir(episode.name, episode.scanlator, episode.url, anime.title, source)
        val files = episodeDir?.listFiles().orEmpty()
            .filter { "video" in it.type.orEmpty() }
            .sortedBy { KeptOriginalVideo.isKeptOriginal(it.name) }

        if (files.isEmpty()) {
            throw Exception(context.stringResource(AYMR.strings.video_list_empty_error))
        }

        val file = files[0]

        return Video(
            videoUrl = file.uri.toString(),
            videoTitle = DOWNLOADED_VIDEO_TITLE_PREFIX + file.uri.toString(),
            initialized = true,
        ).apply { status = Video.State.READY }
    }

    /**
     * Returns true if the episode is downloaded.
     *
     * @param episodeName the name of the episode to query.
     * @param episodeScanlator scanlator of the episode to query
     * @param animeTitle the title of the anime to query.
     * @param sourceId the id of the source of the episode.
     * @param skipCache whether to skip the directory cache and check in the filesystem.
     */
    fun isEpisodeDownloaded(
        episodeName: String,
        episodeScanlator: String?,
        episodeUrl: String,
        animeTitle: String,
        sourceId: Long,
        skipCache: Boolean = false,
    ): Boolean {
        return cache.isEpisodeDownloaded(
            episodeName,
            episodeScanlator,
            episodeUrl,
            animeTitle,
            sourceId,
            skipCache,
        )
    }

    /**
     * Returns the amount of downloaded episodes.
     */
    fun getDownloadCount(): Int {
        return cache.getTotalDownloadCount()
    }

    /**
     * Returns the amount of downloaded/local episodes for an anime.
     *
     * @param anime the anime to check.
     */
    fun getDownloadCount(anime: Anime): Int {
        return if (anime.source == LocalAnimeSource.ID) {
            LocalAnimeSourceFileSystem(storageManager).getFilesInAnimeDirectory(anime.url)
                .count { ArchiveAnime.isSupported(it) }
        } else {
            cache.getDownloadCount(anime)
        }
    }

    /**
     * Returns the size of downloaded episodes.
     */
    fun getDownloadSize(): Long {
        return cache.getTotalDownloadSize()
    }

    /**
     * Returns the size of downloaded/local episodes for an anime.
     *
     * @param anime the anime to check.
     */
    fun getDownloadSize(anime: Anime): Long {
        return if (anime.source == LocalAnimeSource.ID) {
            LocalAnimeSourceFileSystem(storageManager).getAnimeDirectory(anime.url)
                ?.size() ?: 0L
        } else {
            cache.getDownloadSize(anime)
        }
    }

    fun cancelQueuedDownloads(downloads: List<AnimeDownload>) {
        removeFromDownloadQueue(downloads.map { it.episode })
    }

    /**
     * Deletes the directories of a list of downloaded episodes.
     *
     * @param episodes the list of episodes to delete.
     * @param anime the anime of the episodes.
     * @param source the source of the episodes.
     */
    fun deleteEpisodes(episodes: List<Episode>, anime: Anime, source: AnimeSource) {
        scope.launchIO {
            val filteredEpisodes = getEpisodesToDelete(episodes, anime)
            if (filteredEpisodes.isEmpty()) {
                return@launchIO
            }

            removeFromDownloadQueue(filteredEpisodes)
            val (animeDir, episodeDirs) = provider.findEpisodeDirs(
                filteredEpisodes,
                anime,
                source,
            )
            episodeDirs.forEach { it.delete() }
            cache.removeEpisodes(filteredEpisodes, anime)

            // Delete anime directory if empty
            if (animeDir?.listFiles()?.isEmpty() == true) {
                deleteAnime(anime, source, removeQueued = false)
            }
        }
    }

    /**
     * Deletes the directory of a downloaded anime.
     *
     * @param anime the anime to delete.
     * @param source the source of the anime.
     * @param removeQueued whether to also remove queued downloads.
     */
    fun deleteAnime(anime: Anime, source: AnimeSource, removeQueued: Boolean = true) {
        scope.launchIO {
            if (removeQueued) {
                downloader.removeFromQueue(anime)
            }
            provider.findAnimeDir(anime.title, source)?.delete()
            cache.removeAnime(anime)
            // Delete source directory if empty
            val sourceDir = provider.findSourceDir(source)
            if (sourceDir?.listFiles()?.isEmpty() == true) {
                sourceDir.delete()
                cache.removeSource(source)
            }
        }
    }

    /**
     * Removes [episodes] from the queue. Only their downloads are cancelled: the others keep running.
     */
    private fun removeFromDownloadQueue(episodes: List<Episode>) {
        downloader.removeFromQueue(episodes)

        if (downloader.isRunning && queueState.value.isEmpty()) {
            downloader.stop()
        }
    }

    /**
     * Adds a list of episodes to be deleted later.
     *
     * @param episodes the list of episodes to delete.
     * @param anime the anime of the episodes.
     */
    suspend fun enqueueEpisodesToDelete(episodes: List<Episode>, anime: Anime) {
        pendingDeleter.addEpisodes(getEpisodesToDelete(episodes, anime), anime)
    }

    /**
     * Triggers the execution of the deletion of pending episodes.
     */
    fun deletePendingEpisodes() {
        val pendingEpisodes = pendingDeleter.getPendingEpisodes()
        for ((anime, episodes) in pendingEpisodes) {
            val source = sourceManager.get(anime.source) ?: continue
            deleteEpisodes(episodes, anime, source)
        }
    }

    /**
     * Renames source download folder
     *
     * @param oldSource the old source.
     * @param newSource the new source.
     */
    fun renameSource(oldSource: AnimeSource, newSource: AnimeSource) {
        val oldFolder = provider.findSourceDir(oldSource) ?: return
        val newName = provider.getSourceDirName(newSource)

        if (oldFolder.name == newName) return

        val capitalizationChanged = oldFolder.name.equals(newName, ignoreCase = true)
        if (capitalizationChanged) {
            val tempName = newName + AnimeDownloader.TMP_DIR_SUFFIX
            if (!oldFolder.renameTo(tempName)) {
                logcat(LogPriority.ERROR) { "Failed to rename source download folder: ${oldFolder.name}" }
                return
            }
        }

        if (!oldFolder.renameTo(newName)) {
            logcat(LogPriority.ERROR) { "Failed to rename source download folder: ${oldFolder.name}" }
        }
    }

    suspend fun renameAnime(anime: Anime, newTitle: String) {
        val source = sourceManager.getOrStub(anime.source)
        val oldFolder = provider.findAnimeDir(anime.title, source) ?: return
        val newName = provider.getAnimeDirName(newTitle)

        if (oldFolder.name == newName) return

        downloader.removeFromQueue(anime)

        val capitalizationChanged = oldFolder.name.equals(newName, ignoreCase = true)
        if (capitalizationChanged) {
            val tempName = newName + AnimeDownloader.TMP_DIR_SUFFIX
            if (!oldFolder.renameTo(tempName)) {
                logcat(LogPriority.ERROR) { "Failed to rename anime download folder: ${oldFolder.name}" }
                return
            }
        }

        if (oldFolder.renameTo(newName)) {
            cache.renameAnime(anime, oldFolder, newTitle)
        } else {
            logcat(LogPriority.ERROR) { "Failed to rename anime download folder: ${oldFolder.name}" }
        }
    }

    /**
     * Renames an already downloaded episode
     *
     * @param source the source of the anime.
     * @param anime the anime of the episode.
     * @param oldEpisode the existing episode with the old name.
     * @param newEpisode the target episode with the new name.
     */
    suspend fun renameEpisode(source: AnimeSource, anime: Anime, oldEpisode: Episode, newEpisode: Episode) {
        val oldNames = provider.getValidEpisodeDirNames(oldEpisode.name, oldEpisode.scanlator, oldEpisode.url)
        val animeDir = provider.getAnimeDir(anime.title, source)

        // Assume there's only 1 version of the episode name formats present
        val oldFolder = oldNames.asSequence()
            .mapNotNull { animeDir.findFile(it) }
            .firstOrNull()

        var newName = provider.getEpisodeDirName(newEpisode.name, newEpisode.scanlator, newEpisode.url)

        if (oldFolder?.isFile == true) {
            when (oldFolder.extension) {
                "mp4" -> newName += ".mp4"
                "mkv" -> newName += ".mkv"
            }
        }

        if (oldFolder?.name == newName) return

        if (oldFolder?.renameTo(newName) == true) {
            cache.removeEpisode(oldEpisode, anime)
            cache.addEpisode(newName, animeDir, anime)
        } else {
            logcat(LogPriority.ERROR) { "Could not rename downloaded episode: ${oldNames.joinToString()}" }
        }
    }

    private suspend fun getEpisodesToDelete(episodes: List<Episode>, anime: Anime): List<Episode> {
        // Retrieve the categories that are set to exclude from being deleted on read
        val categoriesToExclude =
            downloadPreferences.removeExcludeAnimeCategories.get().map(String::toLong)

        val categoriesForAnime = getCategories.await(anime.id)
            .map { it.id }
            .ifEmpty { listOf(0) }
        val filteredCategoryAnime = if (categoriesForAnime.intersect(categoriesToExclude).isNotEmpty()) {
            episodes.filterNot { it.seen }
        } else {
            episodes
        }

        return if (!downloadPreferences.removeBookmarkedChapters.get()) {
            filteredCategoryAnime.filterNot { it.bookmark }
        } else {
            filteredCategoryAnime
        }
    }

    private fun getEpisodesToDownload(episodes: List<Episode>): List<Episode> {
        return if (!downloadPreferences.downloadFillermarkedItems.get()) {
            episodes.filterNot { it.fillermark }
        } else {
            episodes
        }
    }

    fun statusFlow(): Flow<AnimeDownload> = queueState
        .flatMapLatest { downloads ->
            downloads
                .map { download ->
                    download.statusFlow.drop(1).map { download }
                }
                .merge()
        }
        .onStart {
            emitAll(
                queueState.value.filter { download -> download.status == AnimeDownload.State.DOWNLOADING }
                    .asFlow(),
            )
        }

    fun progressFlow(): Flow<AnimeDownload> = queueState
        .flatMapLatest { downloads ->
            downloads
                .map { download ->
                    merge(download.progressFlow.drop(1), download.conversionFlow.drop(1)).map { download }
                }
                .merge()
        }
        .onStart {
            emitAll(
                queueState.value.filter { download -> download.status == AnimeDownload.State.DOWNLOADING }
                    .asFlow(),
            )
        }

    companion object {
        /** Starts the title of the video [buildVideo] makes for a downloaded episode. */
        const val DOWNLOADED_VIDEO_TITLE_PREFIX = "download: "
    }
}
