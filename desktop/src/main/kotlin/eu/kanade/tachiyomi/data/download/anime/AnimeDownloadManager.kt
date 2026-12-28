package eu.kanade.tachiyomi.data.download.anime

import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/**
 * Pure JVM anime download manager facade matching Android's `AnimeDownloadManager`.
 */
class AnimeDownloadManager(
    rootDir: File,
    val provider: AnimeDownloadProvider = AnimeDownloadProvider(rootDir),
    val cache: AnimeDownloadCache = AnimeDownloadCache(provider),
    val store: AnimeDownloadStore = AnimeDownloadStore(File(rootDir, "anime_download_queue.json")),
    val pendingDeleter: AnimeDownloadPendingDeleter = AnimeDownloadPendingDeleter(
        File(rootDir, "anime_pending_deletes.json"),
    ),
    val issueLog: AnimeDownloadIssueLog = AnimeDownloadIssueLog(File(rootDir, "download_issues_anime.json")),
    val notifier: AnimeDownloadNotifier = AnimeDownloadNotifier(),
    executor: suspend (AnimeDownload) -> Unit = {},
    conditionsProvider: () -> AnimeDownloadConditions? = { null },
    deviceStateProvider: () -> AnimeDownloadConditions.DeviceState = {
        AnimeDownloadConditions.DeviceState(
            isOnline = true,
            isWifi = true,
            isUnmetered = true,
            isCharging = true,
        )
    },
) {
    val downloader = AnimeDownloader(
        provider = provider,
        cache = cache,
        store = store,
        notifier = notifier,
        issueLog = issueLog,
        executor = executor,
        conditionsProvider = conditionsProvider,
        deviceStateProvider = deviceStateProvider,
    )
    val queueState: StateFlow<List<AnimeDownload>> = downloader.queue
    val isDownloaderRunning: StateFlow<Boolean> = downloader.isRunning

    fun downloadEpisodes(downloads: List<AnimeDownload>) {
        downloader.enqueue(downloads)
    }

    fun downloadEpisodesPrioritized(downloads: List<AnimeDownload>, priority: AnimeDownloadPriority) {
        downloader.enqueuePrioritized(downloads, priority)
    }

    fun isEpisodeDownloaded(sourceName: String, animeTitle: String, episodeName: String): Boolean =
        cache.isEpisodeDownloaded(sourceName, animeTitle, episodeName)

    fun getDownloadCount(sourceName: String, animeTitle: String): Int =
        cache.getDownloadCount(sourceName, animeTitle)

    fun deletePendingEpisodes(): Int {
        val pending = pendingDeleter.consumeAll()
        var deleted = 0
        pending.forEach { entry ->
            val dir = provider.findEpisodeDir(entry.sourceName, entry.animeTitle, entry.episodeName)
            if (dir != null && dir.deleteRecursively()) {
                cache.removeEpisode(entry.sourceName, entry.animeTitle, entry.episodeName)
                deleted++
            }
        }
        return deleted
    }

    companion object {
        const val DOWNLOADED_VIDEO_TITLE_PREFIX = "Downloaded: "
    }
}
