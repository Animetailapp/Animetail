package eu.kanade.tachiyomi.ui.browse.manga.extension

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.manga.MangaExtensionFilterScreen as PresentationMangaExtensionFilterScreen

@Composable
fun MangaExtensionFilterScreen(
    appState: DesktopAppState,
    languages: List<String>,
    onBack: () -> Unit,
) {
    PresentationMangaExtensionFilterScreen(
        appState = appState,
        languages = languages,
        onBack = onBack,
    )
}
