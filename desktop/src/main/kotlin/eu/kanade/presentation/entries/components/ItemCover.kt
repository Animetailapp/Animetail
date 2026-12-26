package eu.kanade.presentation.entries.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.animetail.desktop.ui.components.ItemCoverBook

@Composable
fun ItemCover(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    ItemCoverBook(
        url = url,
        contentDescription = contentDescription,
        modifier = modifier,
    )
}
