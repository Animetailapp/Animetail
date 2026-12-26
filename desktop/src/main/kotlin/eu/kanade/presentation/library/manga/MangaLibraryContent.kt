package eu.kanade.presentation.library.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.library.anime.LibraryScreen

@Composable
fun MangaLibraryContent(appState: DesktopAppState) {
    LibraryScreen(appState, MediaType.MANGA)
}
