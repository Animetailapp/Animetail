package eu.kanade.tachiyomi.ui.entries.anime

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.entries.anime.MediaDetailScreen

@Composable
fun AnimeScreen(
    appState: DesktopAppState,
    entry: MediaEntry,
) {
    MediaDetailScreen(appState = appState, initialEntry = entry)
}
