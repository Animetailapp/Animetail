package eu.kanade.tachiyomi.ui.entries.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.core.LibraryDisplayMode
import com.animetail.desktop.track.RelatedMediaItem
import eu.kanade.presentation.browse.anime.RelatedAnimesScreen

@Composable
fun RelatedMangasScreen(
    title: String,
    items: List<RelatedMediaItem>,
    displayMode: LibraryDisplayMode = LibraryDisplayMode.COMFORTABLE_GRID,
    onItemClick: (RelatedMediaItem) -> Unit,
    onBack: () -> Unit,
) {
    RelatedAnimesScreen(
        title = title,
        items = items,
        displayMode = displayMode,
        onItemClick = onItemClick,
        onBack = onBack,
    )
}
