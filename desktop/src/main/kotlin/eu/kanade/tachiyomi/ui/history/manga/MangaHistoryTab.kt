package eu.kanade.tachiyomi.ui.history.manga

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.animetail.desktop.data.HistoryItem
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.history.manga.MangaHistoryRow

object MangaHistoryTab {
    @Composable
    fun title(): String = stringRes("history", "History")

    @Composable
    fun Content(
        viewModel: MangaHistoryViewModel,
        timeFormat: String = "",
        onResume: (HistoryItem) -> Unit,
        onOpenDetail: (HistoryItem) -> Unit,
        onAddToLibrary: (HistoryItem) -> Unit = {},
        onDeleteClick: (HistoryItem) -> Unit = { viewModel.removeHistory(it.id) },
    ) {
        val state by viewModel.state.collectAsState()
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(state.items, key = { it.id }) { item ->
                MangaHistoryRow(
                    item = item,
                    displayTitle = item.entryTitle,
                    displayCover = item.thumbnailUrl,
                    showAddToLibrary = false,
                    timeFormat = timeFormat,
                    onResume = { onResume(item) },
                    onOpenDetail = { onOpenDetail(item) },
                    onAddToLibrary = { onAddToLibrary(item) },
                    onDeleteClick = { onDeleteClick(item) },
                    onDeleteSingleImmediate = { viewModel.removeHistory(item.id) },
                    onDeleteSeriesImmediate = { viewModel.removeHistory(item.id) },
                )
            }
        }
    }
}
