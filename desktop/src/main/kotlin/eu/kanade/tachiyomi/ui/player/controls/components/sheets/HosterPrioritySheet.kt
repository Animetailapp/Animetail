package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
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
import eu.kanade.presentation.player.components.HosterPriorityList

/**
 * 1:1 desktop port of Android's `HosterPrioritySheet`.
 */
@Composable
fun HosterPrioritySheetDialog(
    initialOrder: List<String>,
    initialDisabled: Set<String>,
    onSave: (order: List<String>, disabled: Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var order by remember(initialOrder) { mutableStateOf(initialOrder) }
    var disabled by remember(initialDisabled) { mutableStateOf(initialDisabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("desktop_hoster_priority", "Hoster priority")) },
        text = {
            HosterPriorityList(
                order = order,
                disabled = disabled,
                onOrderChange = { order = it },
                onDisabledChange = { disabled = it },
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(order, disabled) }) {
                Text(stringRes("action_save", "Save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringRes("action_cancel", "Cancel"))
            }
        },
    )
}
