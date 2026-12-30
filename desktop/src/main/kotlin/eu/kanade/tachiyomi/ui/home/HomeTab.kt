package eu.kanade.tachiyomi.ui.home

import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState

object HomeTab {
    @Composable
    fun title(): String = stringRes("label_home", "Home")

    @Composable
    fun Content(appState: DesktopAppState) {
        HomeScreen.Content(appState = appState)
    }
}
