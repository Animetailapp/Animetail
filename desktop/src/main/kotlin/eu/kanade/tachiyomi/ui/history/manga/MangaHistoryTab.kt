package eu.kanade.tachiyomi.ui.history.manga

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.data.HistoryItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.ListGroupHeader
import eu.kanade.presentation.history.anime.HistoryDayGroup
import eu.kanade.presentation.history.manga.MangaHistoryRow
import eu.kanade.presentation.history.manga.components.MangaHistoryItem

object MangaHistoryTab {
    @Composable
    fun title(): String = stringRes("history", "History")

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    fun Content(
        groups: List<HistoryDayGroup>,
        entriesMap: Map<Pair<MediaType, Long>, MediaEntry>,
        timeFormat: String,
        onResume: (HistoryItem, MediaEntry?) -> Unit,
        onOpenDetail: (HistoryItem, MediaEntry?) -> Unit,
        onAddToLibrary: (MediaEntry?) -> Unit,
        onDeleteClick: (HistoryItem) -> Unit,
        onDeleteSingleImmediate: (HistoryItem) -> Unit,
        onDeleteSeriesImmediate: (HistoryItem, String) -> Unit,
    ) {
        val listState = rememberLazyListState()
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                groups.forEach { group ->
                    stickyHeader(key = "day_${group.dayKey}") {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ListGroupHeader(text = group.label)
                        }
                    }
                    items(group.items, key = { "${it.mediaType}_${it.id}" }) { h ->
                        val entry = entriesMap[h.mediaType to h.entryId]
                        val displayTitle = entry?.effectiveTitle ?: h.entryTitle
                        val displayCover = entry?.effectiveCoverUrl ?: h.thumbnailUrl
                        MangaHistoryItem(
                            item = h,
                            displayTitle = displayTitle,
                            displayCover = displayCover,
                            showAddToLibrary = entry != null && !entry.favorite,
                            timeFormat = timeFormat,
                            onResume = { onResume(h, entry) },
                            onOpenDetail = { onOpenDetail(h, entry) },
                            onAddToLibrary = { onAddToLibrary(entry) },
                            onDeleteClick = { onDeleteClick(h) },
                            onDeleteSingleImmediate = { onDeleteSingleImmediate(h) },
                            onDeleteSeriesImmediate = { onDeleteSeriesImmediate(h, displayTitle) },
                        )
                    }
                }
            }
            DesktopVerticalScrollbar(listState)
        }
    }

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
