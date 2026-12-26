package eu.kanade.presentation.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes

/**
 * Desktop port of Android `DeleteLibraryEntryDialog.kt`:
 * hides download checkbox when selection contains only local entries and uses
 * `downloaded_episodes` / `downloaded_chapters`.
 */
@Composable
fun DeleteLibraryEntryDialog(
    count: Int,
    containsOnlyLocal: Boolean,
    isAnime: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (removeFromLibrary: Boolean, deleteDownloads: Boolean) -> Unit,
) {
    var removeFromLibrary by remember { mutableStateOf(true) }
    var deleteDownloads by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringRes("action_remove", "Remove")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringRes("delete_confirmation", "Remove %s?", "$count"))
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { removeFromLibrary = !removeFromLibrary },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = removeFromLibrary, onCheckedChange = { removeFromLibrary = it })
                    Text(
                        if (isAnime) {
                            stringRes("anime_from_library", "Anime from library")
                        } else {
                            stringRes("manga_from_library", "Manga from library")
                        },
                    )
                }
                if (!containsOnlyLocal) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { deleteDownloads = !deleteDownloads },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = deleteDownloads, onCheckedChange = { deleteDownloads = it })
                        Text(
                            if (isAnime) {
                                stringRes("downloaded_episodes", "Downloaded episodes")
                            } else {
                                stringRes("downloaded_chapters", "Downloaded chapters")
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                enabled = removeFromLibrary || deleteDownloads,
                onClick = {
                    onDismissRequest()
                    onConfirm(removeFromLibrary, deleteDownloads)
                },
            ) { Text(stringRes("action_delete", "Delete")) }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringRes("action_cancel", "Cancel"))
            }
        },
    )
}
