package eu.kanade.presentation.browse.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.anime.SourcesFilterScreen

@Composable
fun MangaSourcesFilterScreen(
    appState: DesktopAppState,
    onBack: () -> Unit,
) {
    SourcesFilterScreen(
        appState = appState,
        mediaType = MediaType.MANGA,
        onBack = onBack,
    )
}
