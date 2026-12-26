package eu.kanade.tachiyomi.data.download.manga

import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/**
 * Pure JVM manga download manager facade matching Android's `MangaDownloadManager`.
 */
class MangaDownloadManager(
    rootDir: File,
    val provider: MangaDownloadProvider = MangaDownloadProvider(rootDir),
    val cache: MangaDownloadCache = MangaDownloadCache(provider),
    val store: MangaDownloadStore = MangaDownloadStore(File(rootDir, "manga_download_queue.json")),
    val pendingDeleter: MangaDownloadPendingDeleter = MangaDownloadPendingDeleter(
        File(rootDir, "manga_pending_deletes.json"),
    ),
    val notifier: MangaDownloadNotifier = MangaDownloadNotifier(),
    executor: suspend (MangaDownload) -> Unit = {},
) {
    val downloader = MangaDownloader(provider, cache, store, notifier, executor)
    val queueState: StateFlow<List<MangaDownload>> = downloader.queue
    val isDownloaderRunning: StateFlow<Boolean> = downloader.isRunning

    fun downloadChapters(downloads: List<MangaDownload>) {
        downloader.enqueue(downloads)
    }

    fun isChapterDownloaded(sourceName: String, mangaTitle: String, chapterName: String): Boolean =
        cache.isChapterDownloaded(sourceName, mangaTitle, chapterName)

    fun getDownloadCount(sourceName: String, mangaTitle: String): Int =
        cache.getDownloadCount(sourceName, mangaTitle)

    fun deletePendingChapters(): Int {
        val pending = pendingDeleter.consumeAll()
        var deleted = 0
        pending.forEach { entry ->
            val dir = provider.findChapterDir(entry.sourceName, entry.mangaTitle, entry.chapterName)
            val cbz = provider.getChapterCbzFile(entry.sourceName, entry.mangaTitle, entry.chapterName)
            val removed = (dir != null && dir.deleteRecursively()) || (cbz.exists() && cbz.delete())
            if (removed) {
                cache.removeChapter(entry.sourceName, entry.mangaTitle, entry.chapterName)
                deleted++
            }
        }
        return deleted
    }
}
