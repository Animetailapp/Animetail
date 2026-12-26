package eu.kanade.presentation.entries.manga.components

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.entries.anime.components.CoverBackgroundDialog

@Composable
fun MangaCoverDialog(
    appState: DesktopAppState,
    entry: MediaEntry,
    onDismiss: () -> Unit,
) {
    CoverBackgroundDialog(
        appState = appState,
        entry = entry,
        onDismiss = onDismiss,
    )
}
