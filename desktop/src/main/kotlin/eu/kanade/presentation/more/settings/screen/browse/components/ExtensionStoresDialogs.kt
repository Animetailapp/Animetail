package eu.kanade.presentation.more.settings.screen.browse.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.more.settings.screen.browse.ExtensionStoreEntry

@Composable
fun ExtensionStoreCreateDialog(
    onDismissRequest: () -> Unit,
    onCreate: (url: String) -> Unit,
    storeIndexUrls: Set<String> = emptySet(),
    processing: Boolean = false,
    errorMessage: String? = null,
) {
    var url by remember { mutableStateOf("") }
    val trimmed = url.trim()
    val storeAlreadyExists = storeIndexUrls.contains(trimmed)
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringRes("extensionStoresScreen.addStore.title", "Add extension store")) },
        text = {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text(text = stringRes("extensionStoresScreen.addStoreInput.inputLabel", "Store index URL")) },
                supportingText = {
                    val msg = when {
                        errorMessage != null -> errorMessage

                        storeAlreadyExists -> stringRes(
                            "extensionStoresScreen.addStore.alreadyExists",
                            "This extension store already exists",
                        )

                        else -> stringRes("information_required_plain", "*required")
                    }
                    Text(text = msg)
                },
                isError = errorMessage != null || storeAlreadyExists,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                enabled = !processing && trimmed.isNotEmpty() && !storeAlreadyExists,
                onClick = { onCreate(trimmed) },
            ) {
                Text(
                    text = if (processing) {
                        stringRes("extensionStoresScreen.addStore.processing", "Processing…")
                    } else {
                        stringRes("action_add", "Add")
                    },
                )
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
        title = { Text(text = stringRes("extensionStoresScreen.deleteStore.title", "Remove extension store")) },
        text = {
            Text(
                text = stringRes(
                    "extensionStoresScreen.deleteStore.body",
                    "Do you wish to remove the extension store \"%1\$s\" (%2\$s)?",
                    store.name,
                    store.baseUrl,
                ),
            )
        },
        confirmButton = {
            TextButton(onClick = {
                onDelete()
                onDismissRequest()
            }) {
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
fun ExtensionStoreConfirmDialog(
    onDismissRequest: () -> Unit,
    onCreate: () -> Unit,
    storeIndexUrl: String,
    storeAlreadyExists: Boolean,
    processing: Boolean = false,
    errorMessage: String? = null,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringRes("extensionStoresScreen.addStore.title", "Add extension store")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringRes(
                        "extensionStoresScreen.addStoreDeeplink.bodyText",
                        "Do you wish to add the extension store below?",
                    ),
                )
                OutlinedTextField(
                    value = storeIndexUrl,
                    onValueChange = {},
                    readOnly = true,
                    supportingText = when {
                        storeAlreadyExists -> {
                            {
                                Text(
                                    text = stringRes(
                                        "extensionStoresScreen.addStore.alreadyExists",
                                        "This extension store already exists",
                                    ),
                                )
                            }
                        }

                        errorMessage != null -> {
                            { Text(text = errorMessage) }
                        }

                        else -> null
                    },
                    isError = errorMessage != null || storeAlreadyExists,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onCreate, enabled = !storeAlreadyExists && !processing) {
                Text(
                    text = if (processing) {
                        stringRes("extensionStoresScreen.addStore.processing", "Processing…")
                    } else {
                        stringRes("action_add", "Add")
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringRes("action_cancel", "Cancel"))
            }
        },
    )
}
