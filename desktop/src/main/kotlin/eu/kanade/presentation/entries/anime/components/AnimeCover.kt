package eu.kanade.presentation.entries.anime.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.presentation.entries.components.ItemCover

@Composable
fun AnimeCover(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    ItemCover(
        url = url,
        contentDescription = contentDescription,
        modifier = modifier,
    )
}
