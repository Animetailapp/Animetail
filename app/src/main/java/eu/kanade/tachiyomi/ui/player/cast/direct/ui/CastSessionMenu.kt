package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The connected-device button, like Google Cast's: after confirming, it closes the video on the
 * TV and frees it to connect to another device.
 */
@Composable
internal fun CastSessionMenu(deviceName: String, onDisconnect: () -> Unit) {
    var confirming by remember { mutableStateOf(false) }
    IconButton(onClick = { confirming = true }) {
        Icon(
            imageVector = Icons.Default.CastConnected,
            contentDescription = stringResource(TLMR.strings.cast_disconnect),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            icon = { Icon(Icons.Default.CastConnected, contentDescription = null) },
            title = { Text(stringResource(TLMR.strings.cast_disconnect_title, deviceName)) },
            text = { Text(stringResource(TLMR.strings.cast_disconnect_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirming = false
                        onDisconnect()
                    },
                ) {
                    Text(stringResource(TLMR.strings.cast_disconnect))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text(stringResource(MR.strings.action_cancel)) }
            },
        )
    }
}
