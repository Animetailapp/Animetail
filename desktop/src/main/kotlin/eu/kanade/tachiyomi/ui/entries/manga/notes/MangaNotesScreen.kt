package eu.kanade.tachiyomi.ui.entries.manga.notes

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.entries.manga.MangaNotesDialog

@Composable
fun MangaNotesScreen(
    appState: DesktopAppState,
    entry: MediaEntry,
    onDismiss: () -> Unit,
) {
    MangaNotesDialog(appState = appState, entry = entry, onDismiss = onDismiss)
}
