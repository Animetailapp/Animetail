package eu.kanade.tachiyomi.ui.download.library.domain

import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem

internal enum class DownloadedItemFilter {
    All,
    Unfinished,
    Started,
    Finished,
    Bookmarked,
}

internal enum class DownloadedItemOrder {
    Source,
    NumberAscending,
    NumberDescending,
    Modified,
    Size,
}

/** Keeps the items that match [filter] and puts them in [order]; [DownloadedItemOrder.Source] keeps the given order. */
internal fun filterAndSort(
    items: List<DownloadedItem>,
    filter: DownloadedItemFilter,
    order: DownloadedItemOrder,
): List<DownloadedItem> {
    val visible = when (filter) {
        DownloadedItemFilter.All -> items
        DownloadedItemFilter.Unfinished -> items.filterNot { it.finished }
        DownloadedItemFilter.Started -> items.filter { it.started && !it.finished }
        DownloadedItemFilter.Finished -> items.filter { it.finished }
        DownloadedItemFilter.Bookmarked -> items.filter { it.bookmarked }
    }
    return when (order) {
        DownloadedItemOrder.Source -> visible
        DownloadedItemOrder.NumberAscending -> visible.sortedWith(readingOrder)
        DownloadedItemOrder.NumberDescending -> visible.sortedWith(readingOrder).asReversed()
        DownloadedItemOrder.Modified -> visible.sortedByDescending { it.file?.modifiedAt ?: 0L }
        DownloadedItemOrder.Size -> visible.sortedByDescending { it.file?.bytes ?: -1L }
    }
}

/**
 * The item the main button of a title opens: the one most recently left in the middle, otherwise the lowest-numbered
 * unfinished one (or the lowest of all when everything is finished).
 */
internal fun nextItem(items: List<DownloadedItem>): DownloadedItem? {
    val unfinished = items.filterNot { it.finished }
    return unfinished.filter { it.started }.maxByOrNull { it.position }
        ?: (unfinished.ifEmpty { items }).minWithOrNull(readingOrder)
}

/**
 * Lowest number first. Sources list the newest item first, so their order breaks ties and sorts the items whose
 * number wasn't recognized, which many manga sources leave as -1.
 */
private val readingOrder = compareBy<DownloadedItem> { it.number ?: Double.POSITIVE_INFINITY }
    .thenByDescending { it.sourceOrder }
