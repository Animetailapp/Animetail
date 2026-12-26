package eu.kanade.presentation.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes

@Composable
fun SaveSearchDialog(
    defaultName: String,
    initialQuery: String,
    onSave: (name: String, query: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var searchName by remember(defaultName) { mutableStateOf(defaultName) }
    var searchQueryDraft by remember(initialQuery) { mutableStateOf(initialQuery) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("desktop_save_search", "Save search"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchName,
                    onValueChange = { searchName = it },
                    label = { Text(stringRes("name", "Name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = searchQueryDraft,
                    onValueChange = { searchQueryDraft = it },
                    label = { Text(stringRes("action_search", "Search")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
        },
        confirmButton = {
            Button(
                enabled = searchName.isNotBlank(),
                onClick = { onSave(searchName.trim(), searchQueryDraft.trim()) },
            ) { Text(stringRes("action_save", "Save")) }
        },
    )
}
