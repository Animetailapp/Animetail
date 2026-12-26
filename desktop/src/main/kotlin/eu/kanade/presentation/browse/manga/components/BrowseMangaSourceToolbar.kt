package eu.kanade.presentation.browse.manga.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import eu.kanade.presentation.browse.anime.components.BrowseAnimeSourceToolbar

@Composable
fun BrowseMangaSourceToolbar(
    title: String,
    searchQuery: String,
    searchPlaceholder: String? = null,
    initialSearchExpanded: Boolean = false,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    BrowseAnimeSourceToolbar(
        title = title,
        searchQuery = searchQuery,
        searchPlaceholder = searchPlaceholder,
        initialSearchExpanded = initialSearchExpanded,
        onSearchQueryChange = onSearchQueryChange,
        onSearchSubmit = onSearchSubmit,
        onBack = onBack,
        actions = actions,
    )
}
