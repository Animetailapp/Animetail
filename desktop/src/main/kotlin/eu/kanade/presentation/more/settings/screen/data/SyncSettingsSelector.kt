package eu.kanade.presentation.more.settings.screen.data

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import tachiyomi.presentation.core.components.LabeledCheckbox

data class SyncSettingsOption(
    val key: String,
    val label: String,
    val enabled: Boolean,
)

@Composable
fun SyncSettingsSelector(
    options: List<SyncSettingsOption>,
    onToggle: (key: String, enabled: Boolean) -> Unit,
    onDismissRequest: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = stringRes("label_sync", "Sync")) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
            ) {
                options.forEach { option ->
                    LabeledCheckbox(
                        label = option.label,
                        checked = option.enabled,
                        onCheckedChange = { onToggle(option.key, it) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringRes("action_ok", "OK"))
            }
        },
    )
}
