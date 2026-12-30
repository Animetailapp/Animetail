package eu.kanade.tachiyomi.ui.library.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.library.manga.MangaLibraryContent

object MangaLibraryTab {
    @Composable
    fun title(): String = stringRes("label_manga_library", "Manga")

    @Composable
    fun Content(appState: DesktopAppState) {
        MangaLibraryContent(appState = appState)
    }
}
