package eu.kanade.presentation.entries.manga.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animetail.desktop.track.RelatedMediaItem
import eu.kanade.presentation.entries.anime.components.RelatedAnimesRow

@Composable
fun RelatedMangasRow(
    items: List<RelatedMediaItem>,
    title: String,
    expanded: Boolean,
    showHomeButton: Boolean,
    maxItems: Int,
    onToggleExpanded: () -> Unit,
    onHomeClick: () -> Unit,
    onItemClick: (RelatedMediaItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    RelatedAnimesRow(
        items = items,
        title = title,
        expanded = expanded,
        showHomeButton = showHomeButton,
        maxItems = maxItems,
        onToggleExpanded = onToggleExpanded,
        onHomeClick = onHomeClick,
        onItemClick = onItemClick,
        modifier = modifier,
    )
}
