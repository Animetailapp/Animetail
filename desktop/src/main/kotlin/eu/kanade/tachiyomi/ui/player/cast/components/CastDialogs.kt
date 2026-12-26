package eu.kanade.tachiyomi.ui.player.cast.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes

@Composable
fun CastDisconnectDialog(
    deviceName: String,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("action_cast", "Cast")) },
        text = { Text(deviceName) },
        confirmButton = {
            TextButton(onClick = onDisconnect) {
                Text(stringRes("action_close", "Disconnect"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringRes("action_cancel", "Cancel"))
            }
        },
    )
}
