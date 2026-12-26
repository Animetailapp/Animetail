package eu.kanade.presentation.browse.anime

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopAppState

@Composable
fun MigrateAnimeSourceScreen(appState: DesktopAppState) {
    SourcesTab(appState = appState, mediaType = MediaType.ANIME)
}
