package eu.kanade.presentation.download.library.title

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.download.library.components.DeleteDownloadSelectionDialog
import eu.kanade.presentation.download.library.components.downloadCountText
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadedItemFilter
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadedItemOrder
import eu.kanade.tachiyomi.ui.download.library.domain.filterAndSort
import eu.kanade.tachiyomi.ui.download.library.domain.nextItem
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitleDetails
import eu.kanade.tachiyomi.util.system.localizedItemName
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Composable
internal fun DownloadedItems(
    details: DownloadedTitleDetails,
    anime: Boolean,
    gridState: LazyGridState,
    toolbarInset: Dp,
    opening: Boolean,
    selected: Set<Long>,
    actions: DownloadItemActions,
    reader: DownloadItemMetadataReader,
    onVisible: (List<Long>) -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf(DownloadedItemFilter.All) }
    var itemOrder by rememberSaveable { mutableStateOf(DownloadedItemOrder.Source) }
    var pendingDelete by remember { mutableStateOf<List<DownloadedItem>>(emptyList()) }
    var showItemDetails by remember { mutableStateOf<Long?>(null) }

    val next = remember(details.items) { nextItem(details.items) }
    val finished = remember(details.items) { details.items.filter { it.finished } }
    val items = remember(details.items, filter, itemOrder) { filterAndSort(details.items, filter, itemOrder) }

    val visibleIds = remember(items) { items.map { it.id } }
    SideEffect { onVisible(visibleIds) }

    val preferences = LocalContext.current.appGraph.downloadPreferences
    val layoutPreference = if (anime) preferences.downloadedEpisodeColumns else preferences.downloadedChapterColumns
    val overlayPreference = if (anime) {
        preferences.downloadedEpisodeCardOverlay
    } else {
        preferences.downloadedChapterCardOverlay
    }
    val preferredColumns by layoutPreference.collectAsState()
    val overlay by overlayPreference.collectAsState()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val maxColumns = (maxWidth / (144.dp * LocalDensity.current.fontScale)).toInt().coerceIn(1, 4)
        val gallery = preferredColumns > 0
        val columns = if (gallery) preferredColumns.coerceIn(1, maxColumns) else 1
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
                    onKeepVideos = details.items
                        .filter { it.file?.keptOriginalBytes != null }
                        .takeIf { it.isNotEmpty() }
                        ?.let { converted ->
                            { keep -> actions.onKeepVideo(converted.mapTo(HashSet()) { it.id }, keep) }
                        },
                )
            }
            if (details.description?.isNotBlank() == true || details.genres.isNotEmpty()) {
                item(key = "synopsis", span = { GridItemSpan(maxLineSpan) }) {
                    DownloadedTitleSynopsis(details)
                }
            }
            if (details.items.isNotEmpty()) {
                item(key = "filter", span = { GridItemSpan(maxLineSpan) }) {
                    DownloadedItemsHeader(
                        anime = anime,
                        count = items.size,
                        total = details.items.size,
                        filter = filter,
                        preferredColumns = preferredColumns,
                        visibleColumns = columns,
                        maxColumns = maxColumns,
                        onLayout = layoutPreference::set,
                        overlay = overlay,
                        onOverlay = { overlayPreference.set(!overlay) },
                        order = itemOrder,
                        onFilter = { filter = it },
                        onOrder = { itemOrder = it },
                        onReset = {
                            filter = DownloadedItemFilter.All
                            itemOrder = DownloadedItemOrder.Source
                        },
                    )
                }
            }
            if (items.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    DownloadedItemsEmpty(
                        noItems = details.items.isEmpty(),
                        filtered = filter != DownloadedItemFilter.All,
                        onShowAll = { filter = DownloadedItemFilter.All },
                    )
                }
            }
            items(items, key = { it.id }) { item ->
                DownloadedItemRow(
                    item = item,
                    anime = anime,
                    gallery = gallery,
                    compact = columns > 1,
                    overlay = overlay,
                    opening = opening,
                    cover = details.title.cover,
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

    if (pendingDelete.isNotEmpty()) {
        DeleteDownloadSelectionDialog(
            title = stringResource(TLMR.strings.downloads_delete_selected),
            summary = pendingDelete.singleOrNull()?.let {
                LocalContext.current.localizedItemName(it.name, anime)
            } ?: downloadCountText(anime, pendingDelete.size),
            onDismiss = { pendingDelete = emptyList() },
            onDelete = {
                actions.onDelete(pendingDelete.mapTo(mutableSetOf()) { it.id })
                pendingDelete = emptyList()
            },
        )
    }
    details.items.firstOrNull { it.id == showItemDetails }?.let { item ->
        DownloadedItemDetailsSheet(item, anime, details.title, reader) { showItemDetails = null }
    }
}
