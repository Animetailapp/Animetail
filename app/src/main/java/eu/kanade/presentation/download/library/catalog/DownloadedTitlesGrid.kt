package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadSort
import eu.kanade.tachiyomi.ui.download.library.domain.downloadedTitleColumns
import eu.kanade.tachiyomi.ui.download.library.domain.filterAndSortTitles
import eu.kanade.tachiyomi.ui.download.library.domain.occupiedBytes
import eu.kanade.tachiyomi.ui.download.library.domain.sourcesOf
import eu.kanade.tachiyomi.ui.download.library.model.DownloadCatalog
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import java.text.Collator

@Composable
internal fun DownloadedTitlesGrid(
    catalog: DownloadCatalog,
    gridState: LazyGridState,
    anime: Boolean,
    search: String,
    onResetSearch: () -> Unit,
    onOpenQueue: () -> Unit,
    onRecalculate: () -> Unit,
    onTitle: (Long) -> Unit,
    selected: Set<Long>,
    onToggle: (Long) -> Unit,
    onCatalog: (List<DownloadedTitle>, List<Long>) -> Unit,
    carousel: (@Composable () -> Unit)?,
    mediaTabs: @Composable () -> Unit,
) {
    var membership by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var source by rememberSaveable { mutableStateOf<Long?>(null) }
    var sort by rememberSaveable { mutableStateOf(DownloadSort.Title) }
    var showStorage by rememberSaveable { mutableStateOf(false) }

    val titles = catalog.titles
    val collator = remember { Collator.getInstance() }
    val sources = remember(titles) { sourcesOf(titles, collator) }
    val selectedSource = sources.firstOrNull { it.sourceId == source }
    val filtered = remember(titles, membership, selectedSource?.sourceId, sort, search) {
        filterAndSortTitles(titles, membership, selectedSource?.sourceId, sort, search, collator)
    }
    val visibleIds = remember(filtered) { filtered.map { it.id } }
    SideEffect { onCatalog(titles, visibleIds) }
    val open = { id: Long -> if (selected.isEmpty()) onTitle(id) else onToggle(id) }
    val filteredView = search.isNotBlank() || membership != null || selectedSource != null
    val clearFilters = {
        membership = null
        source = null
        sort = DownloadSort.Title
        onResetSearch()
    }
    val itemCount = remember(titles) { titles.sumOf { it.count } }
    val occupied = remember(titles) { occupiedBytes(titles) }

    LazyVerticalGrid(
        columns = DownloadedTitleCells,
        state = gridState,
        contentPadding = PaddingValues(top = if (carousel == null) 8.dp else 0.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (carousel != null) {
            item(key = "featured", span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    carousel()
                    mediaTabs()
                }
            }
        }
        if (search.isBlank()) {
            item(key = "storage", span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    DownloadStorageCard(
                        anime = anime,
                        titleCount = titles.size,
                        itemCount = itemCount,
                        occupied = occupied,
                        measuring = catalog.measuring,
                        progress = catalog.progress,
                        volume = catalog.volume,
                        onDetails = { showStorage = true },
                    )
                }
            }
        }
        if (titles.isNotEmpty()) {
            item(key = "filters", span = { GridItemSpan(maxLineSpan) }) {
                DownloadedTitlesHeader(
                    shownCount = filtered.size,
                    titleCount = titles.size,
                    filtered = filteredView,
                    membership = membership,
                    sources = sources,
                    selectedSource = selectedSource,
                    sort = sort,
                    onMembership = { membership = it },
                    onSource = { source = it },
                    onSort = { sort = it },
                    onReset = clearFilters.takeIf { filteredView || sort != DownloadSort.Title },
                )
            }
        }
        if (filtered.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                DownloadedTitlesEmpty(noDownloads = titles.isEmpty(), onOpenQueue = onOpenQueue)
            }
        }
        items(filtered, key = { it.id }, contentType = { "title" }) { title ->
            DownloadedTitleCard(
                title,
                anime,
                selected = title.id in selected,
                onClick = { open(title.id) },
                onLongClick = { onToggle(title.id) },
            )
        }
    }

    if (showStorage) {
        DownloadStorageSheet(
            anime = anime,
            catalog = catalog,
            occupied = occupied,
            onTitle = {
                showStorage = false
                onTitle(it)
            },
            onRecalculate = onRecalculate,
            onDismiss = { showStorage = false },
        )
    }
}

private object DownloadedTitleCells : GridCells {
    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
        val count = downloadedTitleColumns(availableSize, 200.dp.roundToPx(), spacing)
        return with(GridCells.Fixed(count)) { calculateCrossAxisCellSizes(availableSize, spacing) }
    }
}
