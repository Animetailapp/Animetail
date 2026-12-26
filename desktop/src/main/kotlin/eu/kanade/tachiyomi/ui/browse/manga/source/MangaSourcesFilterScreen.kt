package eu.kanade.tachiyomi.ui.browse.manga.source

import androidx.compose.runtime.Composable
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.manga.MangaSourcesFilterScreen as PresentationMangaSourcesFilterScreen

@Composable
fun MangaSourcesFilterScreen(
    appState: DesktopAppState,
    onBack: () -> Unit,
) {
    PresentationMangaSourcesFilterScreen(
        appState = appState,
        onBack = onBack,
    )
}
