package eu.kanade.tachiyomi.ui.entries.manga

import androidx.compose.runtime.Composable
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.tachiyomi.ui.entries.anime.EditInfoDialog

@Composable
fun EditMangaDialog(
    appState: DesktopAppState,
    entry: MediaEntry,
    onDismiss: () -> Unit,
) {
    EditInfoDialog(appState = appState, entry = entry, onDismiss = onDismiss)
}
