package eu.kanade.presentation.more.settings.screen.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes

@Composable
fun HosterPriorityDialog(
    initialPriorities: List<String>,
    onConfirm: (List<String>) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val items = remember(initialPriorities) { mutableStateListOf(*initialPriorities.toTypedArray()) }
    var newEntry by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringRes("pref_hosters_priority", "Hoster priority")) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newEntry,
                        onValueChange = { newEntry = it },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        enabled = newEntry.isNotBlank() && newEntry.trim() !in items,
                        onClick = {
                            items.add(newEntry.trim())
                            newEntry = ""
                        },
                    ) {
                        Text(text = stringRes("action_add", "Add"))
                    }
                }
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    itemsIndexed(items) { index, hoster ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${index + 1}. $hoster",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                enabled = index > 0,
                                onClick = {
                                    val moved = items.removeAt(index)
                                    items.add(index - 1, moved)
                                },
                            ) {
                                Icon(Icons.Outlined.ArrowUpward, contentDescription = null)
                            }
                            IconButton(
                                enabled = index < items.lastIndex,
                                onClick = {
                                    val moved = items.removeAt(index)
                                    items.add(index + 1, moved)
                                },
                            ) {
                                Icon(Icons.Outlined.ArrowDownward, contentDescription = null)
                            }
                            IconButton(onClick = { items.removeAt(index) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = stringRes("action_delete", "Delete"))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(items.toList()) }) {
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
