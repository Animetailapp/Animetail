package eu.kanade.presentation.entries.manga.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import eu.kanade.presentation.entries.anime.components.BaseAnimeListItem

@Composable
fun BaseMangaListItem(
    itemKey: Any,
    backgroundColor: Color,
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSecondaryClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    BaseAnimeListItem(
        itemKey = itemKey,
        backgroundColor = backgroundColor,
        interactionSource = interactionSource,
        onClick = onClick,
        onLongClick = onLongClick,
        onSecondaryClick = onSecondaryClick,
        modifier = modifier,
        content = content,
    )
}
