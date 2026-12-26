package eu.kanade.tachiyomi.data.download.manga.model

import eu.kanade.tachiyomi.data.download.model.Download

/**
 * Pure JVM manga download entry model matching Android's `MangaDownload`.
 */
data class MangaDownload(
    val sourceId: Long,
    val sourceName: String,
    val mangaId: Long,
    val mangaTitle: String,
    val chapterId: Long,
    val chapterName: String,
    val chapterNumber: Float = 0f,
) : Download() {
    @Volatile
    var downloadedPages: Int = 0

    @Volatile
    var totalPages: Int = 0

    fun updatePageProgress(done: Int, total: Int) {
        downloadedPages = done.coerceAtLeast(0)
        totalPages = total.coerceAtLeast(0)
        progress = if (totalPages > 0) ((downloadedPages * 100) / totalPages).coerceIn(0, 100) else 0
    }
}
