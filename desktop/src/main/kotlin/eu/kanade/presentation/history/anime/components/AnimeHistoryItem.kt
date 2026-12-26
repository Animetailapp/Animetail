package eu.kanade.presentation.history.anime.components

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.HistoryItem
import eu.kanade.presentation.history.anime.AnimeHistoryRow

/**
 * Desktop counterpart of Android `AnimeHistoryItem.kt`.
 */
@Composable
fun AnimeHistoryItem(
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
    AnimeHistoryRow(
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
