package eu.kanade.tachiyomi.ui.entries.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.entries.manga.MangaScreen as PresentationMangaScreen

@Composable
fun MangaScreen(
    appState: DesktopAppState,
    entry: MediaEntry,
) {
    PresentationMangaScreen(appState = appState, initialEntry = entry)
}
