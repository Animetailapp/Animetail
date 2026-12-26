package eu.kanade.presentation.entries.manga.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes

@Composable
fun ScanlatorFilterDialog(
    availableScanlators: List<String>,
    selectedScanlator: String?,
    onSelectScanlator: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringRes("scanlator", "Scanlator"),
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectScanlator(null)
                            onDismiss()
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = selectedScanlator == null, onClick = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringRes("label_default", "All"),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                availableScanlators.forEach { scanlator ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectScanlator(scanlator)
                                onDismiss()
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selectedScanlator == scanlator, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = scanlator,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        },
        dismissButton = {
            if (selectedScanlator != null) {
                TextButton(
                    onClick = {
                        onSelectScanlator(null)
                        onDismiss()
                    },
                ) {
                    Text(stringRes("action_reset", "Reset"))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringRes("action_close", "Close"))
            }
        },
    )
}
