package eu.kanade.tachiyomi.ui.browse.anime.migration.search

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.anime.MigrateAnimeSearchScreen as PresentationMigrateAnimeSearchScreen

@Composable
fun MigrateAnimeSearchScreen(
    appState: DesktopAppState,
    query: String,
    onQueryChange: (String) -> Unit,
    searchTrigger: Int,
    onBack: () -> Unit,
) {
    PresentationMigrateAnimeSearchScreen(
        appState = appState,
        query = query,
        onQueryChange = onQueryChange,
        searchTrigger = searchTrigger,
        onBack = onBack,
    )
}
