package eu.kanade.presentation.browse

import androidx.compose.runtime.Composable
import eu.kanade.presentation.browse.components.GlobalSearchCardRowItem

@Composable
fun GlobalSerachCard(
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
