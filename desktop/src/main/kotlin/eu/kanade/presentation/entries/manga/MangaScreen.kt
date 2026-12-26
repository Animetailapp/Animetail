package eu.kanade.presentation.entries.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.entries.anime.MediaDetailScreen as SharedMediaDetailScreen

@Composable
fun MangaScreen(
    appState: DesktopAppState,
    initialEntry: MediaEntry,
) {
    SharedMediaDetailScreen(appState = appState, initialEntry = initialEntry)
}
