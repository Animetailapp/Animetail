package eu.kanade.tachiyomi.ui.category.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.category.MangaCategoryScreen

object MangaCategoryTab {
    @Composable
    fun title(): String = stringRes("categories", "Categories")

    @Composable
    fun Content(appState: DesktopAppState) {
        MangaCategoryScreen(appState = appState)
    }
}
