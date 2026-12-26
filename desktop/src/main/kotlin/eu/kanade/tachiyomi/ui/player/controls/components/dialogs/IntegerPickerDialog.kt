package eu.kanade.tachiyomi.ui.player.controls.components.dialogs

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.player.components.OutlinedNumericChooser

/**
 * 1:1 desktop port of Android's `IntegerPickerDialog`.
 */
@Composable
fun IntegerPickerDialog(
    title: String,
    initialValue: Int,
    min: Int,
    max: Int,
    step: Int = 1,
    suffix: String = "",
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember(initialValue) { mutableIntStateOf(initialValue.coerceIn(min, max)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedNumericChooser(
                value = value,
                onChange = { value = it },
                min = min,
                max = max,
                step = step,
                suffix = if (suffix.isNotBlank()) ({ Text(suffix) }) else null,
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value.coerceIn(min, max)) },
                enabled = value in min..max,
            ) {
                Text(stringRes("action_ok", "OK"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringRes("action_cancel", "Cancel"))
            }
        },
    )
}
