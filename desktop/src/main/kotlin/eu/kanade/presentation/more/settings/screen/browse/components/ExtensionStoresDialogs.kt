package eu.kanade.presentation.more.settings.screen.browse.components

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
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoreEntry

@Composable
fun ExtensionStoreCreateDialog(
    onDismissRequest: () -> Unit,
    onCreate: (url: String) -> Unit,
) {
    var url by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringRes("extensionStoresScreen.addStore.title", "Add repo")) },
        text = {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text(text = stringRes("extensionStoresScreen.addStoreInput.inputLabel", "Store index URL")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                enabled = url.trim().startsWith("http"),
                onClick = { onCreate(url.trim()) },
            ) {
                Text(text = stringRes("action_add", "Add"))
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
fun ExtensionStoreDeleteDialog(
    store: ExtensionStoreEntry,
    onDismissRequest: () -> Unit,
    onDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringRes("delete_confirmation", "Delete confirmation")) },
        text = { Text(text = store.name) },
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
