package eu.kanade.presentation.download.library.title

import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes

enum class DownloadedItemOrder(val labelKey: String, val defaultLabel: String) {
    Source("downloads_order_original", "Original"),
    NumberAscending("downloads_order_number_ascending", "Number (asc)"),
    NumberDescending("downloads_order_number_descending", "Number (desc)"),
    Modified("downloads_order_modified", "Modified"),
    Size("downloads_sort_size", "Size"),
}

enum class DownloadedItemFilter(val labelKey: String, val defaultLabel: String) {
    All("all", "All"),
    Unfinished("unread", "Unfinished"),
    Started("downloads_filter_in_progress", "In progress"),
    Finished("completed", "Finished"),
    Bookmarked("action_filter_bookmarked", "Bookmarked"),
}

@Composable
fun DownloadedItemOrder.localizedLabel(): String = stringRes(labelKey, defaultLabel)

@Composable
fun DownloadedItemFilter.localizedLabel(): String = stringRes(labelKey, defaultLabel)

fun filterAndSortDownloadedItems(
    items: List<DownloadedItem>,
    filter: DownloadedItemFilter,
    order: DownloadedItemOrder,
): List<DownloadedItem> {
    val filtered = when (filter) {
        DownloadedItemFilter.All -> items
        DownloadedItemFilter.Unfinished -> items.filter { !it.finished }
        DownloadedItemFilter.Started -> items.filter { it.started && !it.finished }
        DownloadedItemFilter.Finished -> items.filter { it.finished }
        DownloadedItemFilter.Bookmarked -> items.filter { it.bookmarked }
    }
    return when (order) {
        DownloadedItemOrder.Source -> filtered
        DownloadedItemOrder.NumberAscending -> filtered.sortedBy { it.number }
        DownloadedItemOrder.NumberDescending -> filtered.sortedByDescending { it.number }
        DownloadedItemOrder.Modified -> filtered.sortedByDescending { it.file?.modifiedAt ?: 0L }
        DownloadedItemOrder.Size -> filtered.sortedByDescending { it.file?.bytes ?: 0L }
    }
}
