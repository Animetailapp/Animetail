package eu.kanade.tachiyomi.ui.player.cast.components.sheet

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.launch
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** Adds a receiver by IP, for networks where discovery finds nothing. */
@Composable
internal fun AddCastDeviceDialog(addDevice: suspend (String) -> Boolean, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var host by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(TLMR.strings.cast_add_device_by_ip)) },
        text = {
            OutlinedTextField(
                value = host,
                onValueChange = { host = it.trim() },
                singleLine = true,
                placeholder = { Text(stringResource(TLMR.strings.cast_device_ip_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
        },
        confirmButton = {
            TextButton(
                enabled = host.isNotBlank() && !checking,
                onClick = {
                    checking = true
                    scope.launch {
                        val found = addDevice(host)
                        checking = false
                        if (found) {
                            onDismiss()
                        } else {
                            context.toast(context.stringResource(TLMR.strings.cast_device_not_found, host))
                        }
                    }
                },
            ) {
                Text(stringResource(MR.strings.action_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(MR.strings.action_cancel)) }
        },
    )
}
