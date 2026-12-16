package eu.kanade.tachiyomi.ui.download.library.domain

import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import java.text.Collator

internal enum class DownloadSort {
    Title,
    Recent,
    Size,
    Count,
}

/**
 * Titles matching [query] in their name or source, narrowed to [inLibrary] and [sourceId] when given, and sorted by
 * [sort] (ties by title).
 */
internal fun filterAndSortTitles(
    titles: List<DownloadedTitle>,
    inLibrary: Boolean?,
    sourceId: Long?,
    sort: DownloadSort,
    query: String,
    collator: Collator,
): List<DownloadedTitle> {
    val titleOrder = Comparator<DownloadedTitle> { left, right -> collator.compare(left.title, right.title) }
    val order = when (sort) {
        DownloadSort.Title -> titleOrder
        DownloadSort.Recent -> compareByDescending(DownloadedTitle::latestModifiedAt).then(titleOrder)
        DownloadSort.Size -> compareByDescending<DownloadedTitle> { it.bytes ?: -1L }.then(titleOrder)
        DownloadSort.Count -> compareByDescending(DownloadedTitle::count).then(titleOrder)
    }
    val text = query.trim()
    return titles.filter { title ->
        (inLibrary == null || title.inLibrary == inLibrary) &&
            (sourceId == null || title.sourceId == sourceId) &&
            (title.title.contains(text, ignoreCase = true) || title.sourceName.contains(text, ignoreCase = true))
    }.sortedWith(order)
}

/** One entry per source, ordered by name. */
internal fun sourcesOf(titles: List<DownloadedTitle>, collator: Collator): List<DownloadedTitle> =
    titles.distinctBy { it.sourceId }.sortedWith { left, right -> collator.compare(left.sourceName, right.sourceName) }

/** Bytes used by all the titles, or null while a folder is still being measured. A shared folder counts once. */
internal fun occupiedBytes(titles: List<DownloadedTitle>): Long? {
    val byFolder = titles.distinctBy { it.folderUri ?: it.id }
    return byFolder.takeIf { folders -> folders.all { it.bytes != null } }?.sumOf { it.bytes ?: 0L }
}
