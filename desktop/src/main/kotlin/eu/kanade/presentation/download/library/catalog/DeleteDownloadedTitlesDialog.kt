package eu.kanade.presentation.download.library.catalog

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes

@Composable
fun DeleteDownloadedTitlesDialog(
    count: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("delete_downloaded", "Delete downloads")) },
        text = { Text(stringRes("delete_confirmation", "Are you sure you wish to delete \"%s\"?", "$count")) },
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
