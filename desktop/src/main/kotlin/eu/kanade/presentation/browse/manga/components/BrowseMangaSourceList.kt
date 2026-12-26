package eu.kanade.presentation.browse.manga.components

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import eu.kanade.presentation.browse.anime.components.BrowseAnimeSourceListItem

@Composable
fun BrowseMangaSourceListItem(
    entry: MediaEntry,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    BrowseAnimeSourceListItem(
        entry = entry,
        isFavorite = isFavorite,
        onClick = onClick,
        onLongClick = onLongClick,
    )
}
