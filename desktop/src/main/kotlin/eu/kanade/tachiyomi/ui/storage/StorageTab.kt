package eu.kanade.tachiyomi.ui.storage

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.more.storage.StorageScreen

object StorageTab {
    @Composable
    fun Content(appState: DesktopAppState) {
        StorageScreen(appState = appState)
    }
}
