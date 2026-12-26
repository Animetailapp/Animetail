package eu.kanade.presentation.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.data.FeedSavedSearchItem
import eu.kanade.presentation.browse.anime.components.BrowseSourceSimpleToolbar
import eu.kanade.presentation.browse.components.FeedOrderListItem

@Composable
fun FeedOrderScreen(
    title: String,
    items: List<FeedSavedSearchItem>,
    subtitleOf: (FeedSavedSearchItem) -> String,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    onDelete: (FeedSavedSearchItem) -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        BrowseSourceSimpleToolbar(title = title, navigateUp = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(items, key = { _, it -> it.id }) { idx, item ->
                FeedOrderListItem(
                    title = item.name,
                    subtitle = subtitleOf(item),
                    canMoveUp = idx > 0,
                    canMoveDown = idx < items.lastIndex,
                    showMore = false,
                    onMoreClick = {},
                    onMoveUp = { onMove(idx, idx - 1) },
                    onMoveDown = { onMove(idx, idx + 1) },
                    onDelete = { onDelete(item) },
                )
            }
        }
    }
}
