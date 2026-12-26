package eu.kanade.presentation.category

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState

/**
 * Desktop counterpart of Android `MangaCategoryScreen.kt` delegating to [CategoriesManagerScreen].
 */
@Composable
fun MangaCategoryScreen(appState: DesktopAppState) {
    CategoriesManagerScreen(appState)
}
