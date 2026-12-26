package eu.kanade.presentation.browse.anime

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.core.LibraryDisplayMode
import com.animetail.desktop.track.RelatedMediaItem
import eu.kanade.presentation.browse.anime.components.BrowseSourceSimpleToolbar
import eu.kanade.presentation.browse.anime.components.RelatedAnimesComfortableGridItem
import eu.kanade.presentation.browse.anime.components.RelatedAnimesCompactGridItem
import eu.kanade.presentation.browse.anime.components.RelatedAnimesListItem

@Composable
fun RelatedAnimesScreen(
    title: String,
    items: List<RelatedMediaItem>,
    displayMode: LibraryDisplayMode = LibraryDisplayMode.COMFORTABLE_GRID,
    onItemClick: (RelatedMediaItem) -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        BrowseSourceSimpleToolbar(title = title, navigateUp = onBack)
        if (displayMode == LibraryDisplayMode.LIST) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(items, key = { "${it.id}_${it.relationLabel}_${it.title}" }) { rel ->
                    RelatedAnimesListItem(item = rel, onClick = { onItemClick(rel) })
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(120.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items, key = { "${it.id}_${it.relationLabel}_${it.title}" }) { rel ->
                    if (displayMode == LibraryDisplayMode.COMPACT_GRID) {
                        RelatedAnimesCompactGridItem(item = rel, onClick = { onItemClick(rel) })
                    } else {
                        RelatedAnimesComfortableGridItem(item = rel, onClick = { onItemClick(rel) })
                    }
                }
            }
        }
    }
}
