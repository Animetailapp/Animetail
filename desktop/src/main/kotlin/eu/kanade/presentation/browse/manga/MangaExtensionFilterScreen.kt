package eu.kanade.presentation.browse.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.anime.ExtensionLanguageFilterScreen

@Composable
fun MangaExtensionFilterScreen(
    appState: DesktopAppState,
    languages: List<String>,
    onBack: () -> Unit,
) {
    ExtensionLanguageFilterScreen(
        appState = appState,
        languages = languages,
        onBack = onBack,
    )
}
