package eu.kanade.presentation.entries.manga.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.presentation.entries.anime.components.AnimeNotesTextArea

@Composable
fun MangaNotesTextArea(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimeNotesTextArea(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
    )
}
