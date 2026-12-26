package eu.kanade.tachiyomi.ui.browse.anime.extension

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.anime.ExtensionLanguageFilterScreen

@Composable
fun AnimeExtensionFilterScreen(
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
