package eu.kanade.tachiyomi.ui.updates.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.screens.UpdatesScreen

object MangaUpdatesTab {
    @Composable
    fun title(): String = stringRes("label_recent_updates", "Updates")

    @Composable
    fun Content(appState: DesktopAppState) {
        UpdatesScreen(appState = appState)
    }
}
