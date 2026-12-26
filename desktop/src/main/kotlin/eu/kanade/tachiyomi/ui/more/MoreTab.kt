package eu.kanade.tachiyomi.ui.more

import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.more.MoreScreen

object MoreTab {
    @Composable
    fun title(): String = stringRes("label_more", "More")

    @Composable
    fun Content(appState: DesktopAppState) {
        MoreScreen(appState = appState)
    }
}
