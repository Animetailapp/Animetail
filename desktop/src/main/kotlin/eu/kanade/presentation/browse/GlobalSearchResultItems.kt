package eu.kanade.presentation.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.data.MediaEntry

@Composable
fun GlobalSearchResultItems(
    items: List<MediaEntry>,
    isFavorite: (MediaEntry) -> Boolean,
    onItemClick: (MediaEntry) -> Unit,
    onItemLongClick: (MediaEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val uniqueItems = items.distinctBy { "${it.sourceId}_${it.url}" }
        items(uniqueItems, key = { "${it.sourceId}_${it.url}" }) { entry ->
            GlobalSerachCard(
                title = entry.title,
                coverUrl = entry.thumbnailUrl,
                isFavorite = isFavorite(entry),
                onClick = { onItemClick(entry) },
                onLongClick = { onItemLongClick(entry) },
            )
        }
    }
}
