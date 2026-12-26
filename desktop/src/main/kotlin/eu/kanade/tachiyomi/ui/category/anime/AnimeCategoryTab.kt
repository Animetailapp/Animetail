package eu.kanade.tachiyomi.ui.category.anime

import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.category.AnimeCategoryScreen

object AnimeCategoryTab {
    @Composable
    fun title(): String = stringRes("categories", "Categories")

    @Composable
    fun Content(appState: DesktopAppState) {
        AnimeCategoryScreen(appState = appState)
    }
}
