package eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.manga.GlobalMangaSearchScreen as PresentationGlobalMangaSearchScreen

@Composable
fun GlobalMangaSearchScreen(
    appState: DesktopAppState,
    query: String,
    onQueryChange: (String) -> Unit,
    searchTrigger: Int,
    onBack: () -> Unit,
) {
    PresentationGlobalMangaSearchScreen(
        appState = appState,
        query = query,
        onQueryChange = onQueryChange,
        searchTrigger = searchTrigger,
        onBack = onBack,
    )
}
