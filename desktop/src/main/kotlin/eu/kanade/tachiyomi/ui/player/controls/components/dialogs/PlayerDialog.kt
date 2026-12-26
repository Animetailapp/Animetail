package eu.kanade.tachiyomi.ui.player.controls.components.dialogs

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.animetail.desktop.i18n.stringRes

/**
 * 1:1 desktop port of Android's `PlayerDialog`.
 */
@Composable
fun PlayerDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmLabel: String = stringRes("action_ok", "OK"),
    onConfirm: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = content,
        confirmButton = {
            if (onConfirm != null) {
                TextButton(onClick = onConfirm) { Text(confirmLabel) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_close", "Close")) }
        },
    )
}
