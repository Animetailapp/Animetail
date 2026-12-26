package eu.kanade.presentation.entries.manga.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.presentation.entries.anime.components.AnimeInfoHeader

@Composable
fun MangaInfoHeader(
    topAlignCover: Boolean,
    coverContent: @Composable () -> Unit,
    metadataContent: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimeInfoHeader(
        topAlignCover = topAlignCover,
        coverContent = coverContent,
        metadataContent = metadataContent,
        modifier = modifier,
    )
}
