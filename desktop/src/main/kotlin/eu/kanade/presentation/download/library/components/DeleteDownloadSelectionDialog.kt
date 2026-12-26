package eu.kanade.presentation.download.library.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes

@Composable
fun DeleteDownloadSelectionDialog(
    selectedCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("delete_downloaded", "Delete downloads")) },
        text = { Text("${stringRes("delete_downloaded", "Delete")}: $selectedCount") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringRes("action_delete", "Delete"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringRes("action_cancel", "Cancel"))
            }
        },
    )
}
