package eu.kanade.presentation.more.settings.screen.player.editor.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.animetail.desktop.i18n.stringRes

@Composable
fun EditorCreateFileDialog(
    initialName: String = "",
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var fileName by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringRes("action_add", "Create file")) },
        text = {
            OutlinedTextField(
                value = fileName,
                onValueChange = { fileName = it },
                label = { Text(text = stringRes("name", "Name")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                enabled = fileName.isNotBlank(),
                onClick = { onConfirm(fileName.trim()) },
            ) {
                Text(text = stringRes("action_ok", "OK"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringRes("action_cancel", "Cancel"))
            }
        },
    )
}

@Composable
fun EditorDeleteFileDialog(
    fileName: String,
    onDismissRequest: () -> Unit,
    onDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringRes("delete_confirmation", "Delete confirmation")) },
        text = { Text(text = fileName) },
        confirmButton = {
            TextButton(onClick = onDelete) {
                Text(text = stringRes("action_delete", "Delete"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringRes("action_cancel", "Cancel"))
            }
        },
    )
}
