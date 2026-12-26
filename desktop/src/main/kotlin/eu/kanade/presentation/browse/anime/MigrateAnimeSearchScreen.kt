package eu.kanade.presentation.browse.anime

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState

@Composable
fun MigrateAnimeSearchScreen(
    appState: DesktopAppState,
    query: String,
    onQueryChange: (String) -> Unit,
    searchTrigger: Int,
    onBack: () -> Unit,
) {
    GlobalSearchScreen(
        appState = appState,
        query = query,
        onQueryChange = onQueryChange,
        searchTrigger = searchTrigger,
        onBack = onBack,
    )
}
