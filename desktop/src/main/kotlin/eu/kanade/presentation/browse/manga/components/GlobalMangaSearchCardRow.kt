package eu.kanade.presentation.browse.manga.components

import androidx.compose.runtime.Composable
import eu.kanade.presentation.browse.GlobalSerachCard

@Composable
fun GlobalMangaSearchCardRowItem(
    title: String,
    coverUrl: String?,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    GlobalSerachCard(
        title = title,
        coverUrl = coverUrl,
        isFavorite = isFavorite,
        onClick = onClick,
        onLongClick = onLongClick,
    )
}
