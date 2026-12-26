package eu.kanade.domain.items.chapter.model

import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import tachiyomi.core.common.preference.TriState
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.items.chapter.model.Chapter

fun List<Chapter>.applyFilters(
    manga: Manga,
    downloadedOnly: Boolean,
    downloadManager: MangaDownloadManager? = null,
    sourceName: String = manga.source.toString(),
): List<Chapter> {
    val unreadFilter = manga.unreadFilter
    val bookmarkFilter = manga.bookmarkedFilter
    return filter { chapter ->
        if (unreadFilter == TriState.ENABLED_IS && chapter.read) return@filter false
        if (unreadFilter == TriState.ENABLED_NOT && !chapter.read) return@filter false
        if (bookmarkFilter == TriState.ENABLED_IS && !chapter.bookmark) return@filter false
        if (bookmarkFilter == TriState.ENABLED_NOT && chapter.bookmark) return@filter false
        if (downloadedOnly && downloadManager != null) {
            if (!downloadManager.isChapterDownloaded(sourceName, manga.title, chapter.name)) return@filter false
        }
        true
    }
}
