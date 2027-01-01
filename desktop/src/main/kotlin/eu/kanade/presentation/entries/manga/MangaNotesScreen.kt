package eu.kanade.presentation.entries.manga

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.updateNotesByEntry
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.entries.manga.components.MangaNotesTextArea

@Composable
fun MangaNotesDialog(
    appState: DesktopAppState,
    entry: MediaEntry,
    onDismiss: () -> Unit,
) {
    var notes by remember { mutableStateOf(entry.notes) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(stringRes("action_edit_notes", "Edit notes"))
                Text(
                    text = entry.effectiveTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            MangaNotesTextArea(
                value = notes,
                onValueChange = { notes = it },
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    appState.sqlDelight.updateNotesByEntry(entry, notes)
                    onDismiss()
                },
            ) { Text(stringRes("action_save", "Save")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
        },
    )
}
