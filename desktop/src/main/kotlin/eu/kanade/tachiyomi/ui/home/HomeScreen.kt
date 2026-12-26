package eu.kanade.tachiyomi.ui.home

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.home.HomeFeedScreen

object HomeScreen {
    @Composable
    fun Content(appState: DesktopAppState) {
        HomeFeedScreen(appState = appState)
    }
}
