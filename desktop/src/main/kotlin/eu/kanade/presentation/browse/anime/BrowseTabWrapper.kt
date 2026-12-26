package eu.kanade.presentation.browse.anime

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.BrowseScreen

@Composable
fun AnimeBrowseTabWrapper(
    appState: DesktopAppState,
    initialQuery: String = "",
    initialTab: Int = 0,
) {
    BrowseScreen(
        appState = appState,
        initialQuery = initialQuery,
        initialTab = initialTab,
    )
}
