package eu.kanade.presentation.browse.anime

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.FeedSavedSearchItem
import eu.kanade.presentation.browse.FeedOrderScreen

@Composable
fun SourceFeedOrderScreen(
    title: String,
    items: List<FeedSavedSearchItem>,
    subtitleOf: (FeedSavedSearchItem) -> String,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    onDelete: (FeedSavedSearchItem) -> Unit,
    onBack: () -> Unit,
) {
    FeedOrderScreen(
        title = title,
        items = items,
        subtitleOf = subtitleOf,
        onMove = onMove,
        onDelete = onDelete,
        onBack = onBack,
    )
}
