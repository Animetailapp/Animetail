package eu.kanade.tachiyomi.ui.entries.anime.notes

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.entries.anime.EditNotesDialog

@Composable
fun AnimeNotesScreen(
    appState: DesktopAppState,
    entry: MediaEntry,
    onDismiss: () -> Unit,
) {
    EditNotesDialog(appState = appState, entry = entry, onDismiss = onDismiss)
}
