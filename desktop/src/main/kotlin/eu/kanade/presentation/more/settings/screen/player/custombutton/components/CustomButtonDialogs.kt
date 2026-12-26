package eu.kanade.presentation.more.settings.screen.player.custombutton.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.more.settings.screen.player.custombutton.CustomButtonEntry

@Composable
fun CustomButtonCreateDialog(
    onDismissRequest: () -> Unit,
    onCreate: (name: String, content: String, longPressContent: String, onStartup: String) -> Unit,
) {
    CustomButtonEditorDialog(
        title = stringRes("action_add", "Add"),
        initialName = "",
        initialContent = "",
        initialLongPressContent = "",
        initialOnStartup = "",
        onDismissRequest = onDismissRequest,
        onConfirm = onCreate,
    )
}

@Composable
fun CustomButtonEditDialog(
    button: CustomButtonEntry,
    onDismissRequest: () -> Unit,
    onEdit: (name: String, content: String, longPressContent: String, onStartup: String) -> Unit,
) {
    CustomButtonEditorDialog(
        title = stringRes("action_edit", "Edit"),
        initialName = button.name,
        initialContent = button.content,
        initialLongPressContent = button.longPressContent,
        initialOnStartup = button.onStartup,
        onDismissRequest = onDismissRequest,
        onConfirm = onEdit,
    )
}

@Composable
private fun CustomButtonEditorDialog(
    title: String,
    initialName: String,
    initialContent: String,
    initialLongPressContent: String,
    initialOnStartup: String,
    onDismissRequest: () -> Unit,
    onConfirm: (name: String, content: String, longPressContent: String, onStartup: String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var content by remember { mutableStateOf(initialContent) }
    var longPressContent by remember { mutableStateOf(initialLongPressContent) }
    var onStartup by remember { mutableStateOf(initialOnStartup) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(text = stringRes("name", "Name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(text = "Lua") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = longPressContent,
                    onValueChange = { longPressContent = it },
                    label = { Text(text = "Long press Lua") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = onStartup,
                    onValueChange = { onStartup = it },
                    label = { Text(text = "Startup Lua") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && content.isNotBlank(),
                onClick = { onConfirm(name, content, longPressContent, onStartup) },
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
fun CustomButtonDeleteDialog(
    button: CustomButtonEntry,
    onDismissRequest: () -> Unit,
    onDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringRes("delete_confirmation", "Delete confirmation")) },
        text = { Text(text = button.name) },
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
