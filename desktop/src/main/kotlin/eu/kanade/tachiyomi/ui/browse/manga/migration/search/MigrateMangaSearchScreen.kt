package eu.kanade.tachiyomi.ui.browse.manga.migration.search

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.manga.MigrateMangaSearchScreen as PresentationMigrateMangaSearchScreen

@Composable
fun MigrateMangaSearchScreen(
    appState: DesktopAppState,
    query: String,
    onQueryChange: (String) -> Unit,
    searchTrigger: Int,
    onBack: () -> Unit,
) {
    PresentationMigrateMangaSearchScreen(
        appState = appState,
        query = query,
        onQueryChange = onQueryChange,
        searchTrigger = searchTrigger,
        onBack = onBack,
    )
}
