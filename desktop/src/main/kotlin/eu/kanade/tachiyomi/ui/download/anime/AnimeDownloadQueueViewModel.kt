package eu.kanade.tachiyomi.ui.download.anime

import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import kotlinx.coroutines.flow.StateFlow

/**
 * Pure JVM state holder for the anime download queue matching Android's `AnimeDownloadQueueViewModel`.
 */
class AnimeDownloadQueueViewModel(
    private val downloadManager: AnimeDownloadManager,
) {
    val queue: StateFlow<List<AnimeDownload>> = downloadManager.queueState
    val isRunning: StateFlow<Boolean> = downloadManager.isDownloaderRunning

    fun pause() {
        downloadManager.downloader.stop()
    }

    fun remove(episodeId: Long) {
        downloadManager.downloader.removeFromQueue(episodeId)
    }

    fun clear() {
        downloadManager.downloader.clearQueue()
    }
}
