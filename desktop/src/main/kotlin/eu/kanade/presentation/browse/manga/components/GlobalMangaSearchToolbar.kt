package eu.kanade.presentation.browse.manga.components

import androidx.compose.runtime.Composable
import eu.kanade.presentation.browse.anime.components.GlobalAnimeSearchToolbar

@Composable
fun GlobalMangaSearchToolbar(
    query: String,
    progressDone: Int,
    progressTotal: Int,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onBack: () -> Unit,
) {
    GlobalAnimeSearchToolbar(
        query = query,
        progressDone = progressDone,
        progressTotal = progressTotal,
        onQueryChange = onQueryChange,
        onSearchSubmit = onSearchSubmit,
        onBack = onBack,
    )
}
