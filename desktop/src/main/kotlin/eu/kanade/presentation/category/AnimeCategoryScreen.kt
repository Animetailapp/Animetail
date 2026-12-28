package eu.kanade.presentation.category

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopAppState

/**
 * Desktop counterpart of Android `AnimeCategoryScreen.kt` delegating to [CategoriesManagerScreen].
 */
@Composable
fun AnimeCategoryScreen(appState: DesktopAppState) {
    CategoriesManagerScreen(appState, initialType = MediaType.ANIME, embedded = true)
}
