package eu.kanade.tachiyomi.ui.library.anime

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.library.anime.LibraryScreen

object AnimeLibraryTab {
    @Composable
    fun title(): String = stringRes("label_anime_library", "Anime")

    @Composable
    fun Content(appState: DesktopAppState) {
        LibraryScreen(appState = appState, mediaType = MediaType.ANIME)
    }
}
