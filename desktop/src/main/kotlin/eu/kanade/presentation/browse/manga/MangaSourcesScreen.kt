package eu.kanade.presentation.browse.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.anime.SourcesTab

@Composable
fun MangaSourcesScreen(appState: DesktopAppState) {
    SourcesTab(appState = appState, mediaType = MediaType.MANGA)
}
