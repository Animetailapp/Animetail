package eu.kanade.presentation.browse.manga.components

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import eu.kanade.presentation.browse.anime.components.BrowseAnimeSourceCompactGridItem

@Composable
fun BrowseMangaSourceCompactGridItem(
    entry: MediaEntry,
    isFavorite: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    BrowseAnimeSourceCompactGridItem(
        entry = entry,
        isFavorite = isFavorite,
        compact = compact,
        onClick = onClick,
        onLongClick = onLongClick,
    )
}
