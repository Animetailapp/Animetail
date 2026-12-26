package eu.kanade.tachiyomi.ui.stats

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.more.stats.StatsScreen

object StatsTab {
    @Composable
    fun Content(appState: DesktopAppState) {
        StatsScreen(appState = appState)
    }
}
