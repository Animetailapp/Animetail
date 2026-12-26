package eu.kanade.tachiyomi.ui.browse.manga.source

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.manga.MangaSourcesScreen

@Composable
fun MangaSourcesTab(appState: DesktopAppState) {
    MangaSourcesScreen(appState = appState)
}
