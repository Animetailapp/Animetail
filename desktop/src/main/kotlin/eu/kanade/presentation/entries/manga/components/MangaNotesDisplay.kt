package eu.kanade.presentation.entries.manga.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.presentation.entries.anime.components.AnimeNotesDisplay

@Composable
fun MangaNotesDisplay(
    notes: String,
    modifier: Modifier = Modifier,
    maxLines: Int = 3,
) {
    AnimeNotesDisplay(
        notes = notes,
        modifier = modifier,
        maxLines = maxLines,
    )
}
