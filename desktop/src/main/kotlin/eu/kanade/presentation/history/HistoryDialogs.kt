package eu.kanade.presentation.history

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
 * Desktop port of Android `HistoryDialogs.kt` matching Anime vs Manga localization 1:1.
 */
@Composable
fun HistoryDeleteDialog(
    displayTitle: String,
    itemName: String,
    isAnime: Boolean,
    onDismissRequest: () -> Unit,
    onDelete: (removeAllForEntry: Boolean) -> Unit,
) {
    var removeAllForEntry by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringRes("action_remove", "Remove")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isAnime) {
                        stringRes(
                            "dialog_with_checkbox_remove_description_anime",
                            "This will remove the watch date of this episode. Are you sure?",
                        )
                    } else {
                        stringRes(
                            "dialog_with_checkbox_remove_description",
                            "This will remove the read date of this chapter. Are you sure?",
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "$displayTitle · $itemName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { removeAllForEntry = !removeAllForEntry },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = removeAllForEntry,
                        onCheckedChange = { removeAllForEntry = it },
                    )
                    Text(
                        text = if (isAnime) {
                            stringRes(
                                "dialog_with_checkbox_reset_anime",
                                "Reset all episodes for this anime",
                            )
                        } else {
                            stringRes(
                                "dialog_with_checkbox_reset",
                                "Reset all chapters for this manga",
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                onClick = {
                    onDelete(removeAllForEntry)
                    onDismissRequest()
                },
            ) {
                Text(stringRes("action_remove", "Remove"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringRes("action_cancel", "Cancel"))
            }
        },
    )
}

@Composable
fun HistoryDeleteAllDialog(
    onDismissRequest: () -> Unit,
    onDeleteAll: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringRes("action_remove_everything", "Remove everything")) },
        text = {
            Text(stringRes("clear_history_confirmation", "Are you sure? All history will be lost."))
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                onClick = {
                    onDeleteAll()
                    onDismissRequest()
                },
            ) { Text(stringRes("action_ok", "OK")) }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringRes("action_cancel", "Cancel")) }
        },
    )
}
