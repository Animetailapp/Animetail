package eu.kanade.tachiyomi.ui.browse.anime.source

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.anime.SourcesTab

@Composable
fun AnimeSourcesTab(appState: DesktopAppState) {
    SourcesTab(appState = appState, mediaType = MediaType.ANIME)
}
