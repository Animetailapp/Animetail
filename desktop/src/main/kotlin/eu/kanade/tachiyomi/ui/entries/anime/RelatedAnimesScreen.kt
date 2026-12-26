package eu.kanade.tachiyomi.ui.entries.anime

import androidx.compose.runtime.Composable
import com.animetail.desktop.core.LibraryDisplayMode
import com.animetail.desktop.track.RelatedMediaItem
import eu.kanade.presentation.browse.anime.RelatedAnimesScreen as PresentationRelatedAnimesScreen

@Composable
fun RelatedAnimesScreen(
    title: String,
    items: List<RelatedMediaItem>,
    displayMode: LibraryDisplayMode = LibraryDisplayMode.COMFORTABLE_GRID,
    onItemClick: (RelatedMediaItem) -> Unit,
    onBack: () -> Unit,
) {
    PresentationRelatedAnimesScreen(
        title = title,
        items = items,
        displayMode = displayMode,
        onItemClick = onItemClick,
        onBack = onBack,
    )
}
