package eu.kanade.presentation.history.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.HistoryItem
import eu.kanade.presentation.history.anime.AnimeHistoryRow

/**
 * Manga history row sharing layout and hover/context menu behavior with [AnimeHistoryRow].
 */
@Composable
fun MangaHistoryRow(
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
