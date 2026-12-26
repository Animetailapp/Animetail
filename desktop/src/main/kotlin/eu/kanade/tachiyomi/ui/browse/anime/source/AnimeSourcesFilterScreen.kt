package eu.kanade.tachiyomi.ui.browse.anime.source

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.browse.anime.SourcesFilterScreen

@Composable
fun AnimeSourcesFilterScreen(
    appState: DesktopAppState,
    onBack: () -> Unit,
) {
    SourcesFilterScreen(
        appState = appState,
        mediaType = MediaType.ANIME,
        onBack = onBack,
    )
}
