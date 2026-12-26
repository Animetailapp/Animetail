package eu.kanade.domain.download.manga.interactor

import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.items.chapter.model.Chapter

class DeleteChapterDownload(
    private val downloadManager: MangaDownloadManager,
) {
    fun awaitAll(manga: Manga, sourceName: String = manga.source.toString(), vararg chapters: Chapter) {
        chapters.forEach { ch ->
            val dir = downloadManager.provider.findChapterDir(sourceName, manga.title, ch.name)
            val cbz = downloadManager.provider.getChapterCbzFile(sourceName, manga.title, ch.name)
            val removed = (dir != null && dir.deleteRecursively()) || (cbz.exists() && cbz.delete())
            if (removed) {
                downloadManager.cache.removeChapter(sourceName, manga.title, ch.name)
            }
        }
    }
}
