package eu.kanade.presentation.history.manga.components

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.HistoryItem
import eu.kanade.presentation.history.manga.MangaHistoryRow

/**
 * Desktop counterpart of Android `MangaHistoryItem.kt`.
 */
@Composable
fun MangaHistoryItem(
    item: HistoryItem,
    displayTitle: String,
    displayCover: String?,
    showAddToLibrary: Boolean,
    timeFormat: String,
    onResume: () -> Unit,
    onOpenDetail: () -> Unit,
    onAddToLibrary: () -> Unit,
    onDeleteClick: () -> Unit,
    onDeleteSingleImmediate: () -> Unit,
    onDeleteSeriesImmediate: () -> Unit,
) {
    MangaHistoryRow(
        item = item,
        displayTitle = displayTitle,
        displayCover = displayCover,
        showAddToLibrary = showAddToLibrary,
        timeFormat = timeFormat,
        onResume = onResume,
        onOpenDetail = onOpenDetail,
        onAddToLibrary = onAddToLibrary,
        onDeleteClick = onDeleteClick,
        onDeleteSingleImmediate = onDeleteSingleImmediate,
        onDeleteSeriesImmediate = onDeleteSeriesImmediate,
    )
}
