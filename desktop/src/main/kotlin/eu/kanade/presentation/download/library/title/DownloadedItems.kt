package eu.kanade.presentation.download.library.title

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.download.library.components.DeleteDownloadSelectionDialog
import eu.kanade.presentation.download.library.components.DownloadsFilterControl
import eu.kanade.presentation.download.library.components.DownloadsFilterMenuHeading
import eu.kanade.presentation.download.library.components.DownloadsFilterOption
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Sort

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DownloadedItems(
    details: DownloadedTitleDetails,
    anime: Boolean,
    toolbarInset: Dp = 0.dp,
    opening: Boolean = false,
    selected: Set<Long> = emptySet(),
    actions: DownloadItemActions,
    reader: DownloadItemMetadataReader = DownloadItemMetadataReader.defaultLocal(),
    gridState: LazyGridState = rememberLazyGridState(),
    preferredColumns: Int = 1,
    overlay: Boolean = true,
    onVisible: (List<Long>) -> Unit = {},
) {
    var filter by rememberSaveable { mutableStateOf(DownloadedItemFilter.All) }
    var itemOrder by rememberSaveable { mutableStateOf(DownloadedItemOrder.Source) }
    var pendingDelete by remember { mutableStateOf<List<DownloadedItem>>(emptyList()) }
    var showItemDetails by remember { mutableStateOf<Long?>(null) }

    val next = remember(details.items) {
        details.items.firstOrNull { !it.finished } ?: details.items.firstOrNull()
    }
    val finished = remember(details.items) { details.items.filter { it.finished } }
    val items = remember(details.items, filter, itemOrder) {
        filterAndSortDownloadedItems(details.items, filter, itemOrder)
    }

    val visibleIds = remember(items) { items.map { it.id } }
    SideEffect { onVisible(visibleIds) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val maxColumns = (maxWidth / (160.dp * LocalDensity.current.fontScale)).toInt().coerceIn(1, 4)
        val gallery = preferredColumns > 1
        val columns = if (gallery) preferredColumns.coerceIn(1, maxColumns) else 1
        val totalBytes = remember(details.items) { details.items.sumOf { it.file?.bytes ?: 0L } }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item(key = "title", span = { GridItemSpan(maxLineSpan) }) {
                DownloadedTitleHero(
                    details = details,
                    anime = anime,
                    toolbarInset = toolbarInset,
                    next = next,
                    finishedCount = finished.size,
                    opening = opening,
                    onOpen = { item -> actions.onOpen(item, null) },
                    onCastAll = actions.onCastAll,
                    onDetails = actions.onOpenTitle,
                    onDeleteFinished = if (finished.isNotEmpty()) ({ pendingDelete = finished }) else null,
                    onDeleteAll = if (details.items.isNotEmpty()) ({ pendingDelete = details.items }) else null,
                )
            }
            if (!details.description.isNullOrBlank() || details.genres.isNotEmpty()) {
                item(key = "synopsis", span = { GridItemSpan(maxLineSpan) }) {
                    DownloadedTitleSynopsis(
                        description = details.description,
                        genres = details.genres,
                    )
                }
            }
            if (details.items.isNotEmpty()) {
                item(key = "filters", span = { GridItemSpan(maxLineSpan) }) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DownloadsFilterControl(
                            label = filter.localizedLabel(),
                            active = filter != DownloadedItemFilter.All,
                            icon = Icons.Outlined.FilterList,
                        ) { close ->
                            DownloadsFilterMenuHeading(stringRes("action_filter", "Filter"))
                            DownloadedItemFilter.entries.forEach { option ->
                                DownloadsFilterOption(
                                    label = option.localizedLabel(),
                                    close = close,
                                    selected = filter == option,
                                    onClick = { filter = option },
                                )
                            }
                        }
                        DownloadsFilterControl(
                            label = itemOrder.localizedLabel(),
                            active = itemOrder != DownloadedItemOrder.Source,
                            icon = MaterialSymbols.AutoMirroredRounded.Sort,
                        ) { close ->
                            DownloadsFilterMenuHeading(stringRes("action_sort", "Sort"))
                            DownloadedItemOrder.entries.forEach { option ->
                                DownloadsFilterOption(
                                    label = option.localizedLabel(),
                                    close = close,
                                    selected = itemOrder == option,
                                    onClick = { itemOrder = option },
                                )
                            }
                        }
                    }
                }
                item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                    DownloadedItemsHeader(
                        title = details.title,
                        itemCount = items.size,
                        totalBytes = totalBytes,
                    )
                }
            }
            if (items.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    DownloadedItemsEmpty()
                }
            } else {
                items(items, key = { it.id }) { item ->
                    DownloadedItemRow(
                        item = item,
                        anime = anime,
                        gallery = gallery,
                        compact = columns > 1,
                        overlay = overlay,
                        opening = opening,
                        cover = details.cover,
                        resuming = item.id == next?.id && item.started && !item.finished,
                        reader = reader,
                        selected = item.id in selected,
                        selecting = selected.isNotEmpty(),
                        actions = actions,
                        onShowDetails = { showItemDetails = item.id },
                        onRequestDelete = { pendingDelete = listOf(item) },
                    )
                }
            }
        }
    }

    if (pendingDelete.isNotEmpty()) {
        DeleteDownloadSelectionDialog(
            selectedCount = pendingDelete.size,
            onConfirm = {
                actions.onDelete(pendingDelete.mapTo(mutableSetOf()) { it.id })
                pendingDelete = emptyList()
            },
            onDismiss = { pendingDelete = emptyList() },
        )
    }
    details.items.firstOrNull { it.id == showItemDetails }?.let { item ->
        DownloadedItemDetailsSheet(
            item = item,
            anime = anime,
            title = details.title,
            cover = details.cover,
            reader = reader,
            onDismiss = { showItemDetails = null },
        )
    }
}
