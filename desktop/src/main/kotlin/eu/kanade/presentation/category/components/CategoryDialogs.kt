package eu.kanade.presentation.category.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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

/**
 * Desktop counterpart of Android `CategoryDialogs.kt` (Create, Rename, Delete).
 */
@Composable
fun CategoryCreateDialog(
    onDismissRequest: () -> Unit,
    onCreate: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringRes("action_add_category", "Add category")) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringRes("categories", "Name")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onCreate(name.trim())
                    onDismissRequest()
                },
            ) { Text(stringRes("action_add", "Add")) }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringRes("action_cancel", "Cancel")) }
        },
    )
}

@Composable
fun CategoryRenameDialog(
    currentName: String,
    onDismissRequest: () -> Unit,
    onRename: (String) -> Unit,
) {
    var name by remember(currentName) { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringRes("action_rename_category", "Rename category")) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringRes("categories", "Name")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onRename(name.trim())
                    onDismissRequest()
                },
            ) { Text(stringRes("action_ok", "OK")) }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringRes("action_cancel", "Cancel")) }
        },
    )
}

@Composable
fun CategoryDeleteDialog(
    categoryName: String,
    onDismissRequest: () -> Unit,
    onDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringRes("delete_category", "Delete category")) },
        text = { Text(stringRes("delete_category_confirmation", "Delete \"%s\"?", categoryName)) },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                onClick = {
                    onDelete()
                    onDismissRequest()
                },
            ) { Text(stringRes("action_delete", "Delete")) }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) { Text(stringRes("action_cancel", "Cancel")) }
        },
    )
}
