package eu.kanade.tachiyomi.ui.browse

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.BrowseScreen

@Composable
fun BrowseTab(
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
