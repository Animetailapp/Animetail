package eu.kanade.tachiyomi.ui.download.manga

import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload
import kotlinx.coroutines.flow.StateFlow

/**
 * Pure JVM state holder for the manga download queue matching Android's `MangaDownloadQueueViewModel`.
 */
class MangaDownloadQueueViewModel(
    private val downloadManager: MangaDownloadManager,
) {
    val queue: StateFlow<List<MangaDownload>> = downloadManager.queueState
    val isRunning: StateFlow<Boolean> = downloadManager.isDownloaderRunning

    fun pause() {
        downloadManager.downloader.stop()
    }

    fun remove(chapterId: Long) {
        downloadManager.downloader.removeFromQueue(chapterId)
    }

    fun clear() {
        downloadManager.downloader.clearQueue()
    }
}
