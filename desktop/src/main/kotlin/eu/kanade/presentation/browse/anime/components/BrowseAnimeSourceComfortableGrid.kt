package eu.kanade.presentation.browse.anime.components

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry

@Composable
fun BrowseAnimeSourceComfortableGridItem(
    entry: MediaEntry,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    BrowseAnimeSourceCompactGridItem(
        entry = entry,
        isFavorite = isFavorite,
        compact = false,
        onClick = onClick,
        onLongClick = onLongClick,
    )
}
