package eu.kanade.presentation.download.library.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.download.DownloadedTitleSummary
import com.animetail.desktop.i18n.stringRes

/**
 * 1:1 desktop port of Android's `DownloadedTitlesGrid`.
 */
@Composable
fun DownloadedTitlesGrid(
    titles: List<DownloadedTitleSummary>,
    sourceNameResolver: (Long) -> String,
    anime: Boolean,
    search: String,
    storagePath: String?,
    volumeTotalBytes: Long,
    volumeFreeBytes: Long,
    selected: Set<Long>,
    onTitle: (Long) -> Unit,
    onToggleSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
    gridState: LazyGridState = rememberLazyGridState(),
    carousel: (@Composable () -> Unit)? = null,
    mediaTabs: (@Composable () -> Unit)? = null,
) {
    var showStorage by remember { mutableStateOf(false) }

    val filtered = remember(titles, search) {
        if (search.isBlank()) {
            titles
        } else {
            titles.filter { it.entry.title.contains(search.trim(), ignoreCase = true) }
        }
    }
    val occupiedBytes = remember(titles) { titles.sumOf { it.totalSizeBytes } }
    val openItem = { id: Long -> if (selected.isEmpty()) onTitle(id) else onToggleSelect(id) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        state = gridState,
        contentPadding = PaddingValues(top = if (carousel == null) 8.dp else 0.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        if (carousel != null) {
            item(key = "featured", span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    carousel()
                    mediaTabs?.invoke()
                }
            }
        } else if (mediaTabs != null) {
            item(key = "tabs", span = { GridItemSpan(maxLineSpan) }) {
                mediaTabs()
            }
        }

        if (search.isBlank()) {
            item(key = "storage", span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    DownloadStorageCard(
                        label = stringRes("downloads_storage_details", "Storage details"),
                        usedBytes = occupiedBytes,
                        totalBytes = volumeTotalBytes,
                    )
                }
            }
        }

        if (titles.isNotEmpty()) {
            item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                DownloadedTitlesHeader(
                    title = stringRes("label_downloaded", "Downloads"),
                    count = filtered.size,
                    trailing = {
                        TextButton(onClick = { showStorage = true }) {
                            Text(stringRes("downloads_storage_details", "Details"))
                        }
                    },
                )
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                DownloadedTitlesEmpty()
            }
        } else {
            items(filtered, key = { it.entry.id }, contentType = { "title" }) { title ->
                DownloadedTitleCard(
                    title = title,
                    sourceName = sourceNameResolver(title.entry.sourceId),
                    anime = anime,
                    selected = title.entry.id in selected,
                    onClick = { openItem(title.entry.id) },
                    onLongClick = { onToggleSelect(title.entry.id) },
                )
            }
        }
    }

    if (showStorage) {
        DownloadStorageSheet(
            anime = anime,
            titles = titles,
            sourceNameResolver = sourceNameResolver,
            storagePath = storagePath,
            occupiedBytes = occupiedBytes,
            volumeTotalBytes = volumeTotalBytes,
            volumeFreeBytes = volumeFreeBytes,
            onTitle = {
                showStorage = false
                onTitle(it)
            },
            onDismiss = { showStorage = false },
        )
    }
}
