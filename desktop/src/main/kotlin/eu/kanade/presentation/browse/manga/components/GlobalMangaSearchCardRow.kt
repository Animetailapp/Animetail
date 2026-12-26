package eu.kanade.presentation.browse.manga.components

import androidx.compose.runtime.Composable
import eu.kanade.presentation.browse.components.GlobalSearchCardRowItem

@Composable
fun GlobalMangaSearchCardRowItem(
    title: String,
    coverUrl: String?,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    GlobalSearchCardRowItem(
        title = title,
        coverUrl = coverUrl,
        isFavorite = isFavorite,
        onClick = onClick,
        onLongClick = onLongClick,
    )
}
