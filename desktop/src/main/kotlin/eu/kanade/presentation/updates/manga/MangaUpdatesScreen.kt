package eu.kanade.presentation.updates.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.updates.anime.UpdatesScreen

@Composable
fun MangaUpdatesScreen(
    appState: DesktopAppState,
    onSelectType: ((MediaType) -> Unit)? = null,
) {
    UpdatesScreen(
        appState = appState,
        initialType = MediaType.MANGA,
        onSelectType = onSelectType,
    )
}
