package eu.kanade.presentation.browse.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState

@Composable
fun MigrateMangaSearchScreen(
    appState: DesktopAppState,
    query: String,
    onQueryChange: (String) -> Unit,
    searchTrigger: Int,
    onBack: () -> Unit,
) {
    GlobalMangaSearchScreen(
        appState = appState,
        query = query,
        onQueryChange = onQueryChange,
        searchTrigger = searchTrigger,
        onBack = onBack,
    )
}
