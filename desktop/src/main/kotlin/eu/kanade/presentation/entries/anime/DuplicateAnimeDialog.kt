package eu.kanade.presentation.entries.anime

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.ui.components.ItemCoverBook

@Composable
fun DuplicateAnimeDialog(
    duplicate: MediaEntry,
    sourceName: String,
    onDismiss: () -> Unit,
    onShowExisting: () -> Unit,
    onMigrate: () -> Unit,
    onAddAnyway: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("desktop_already_in_library", "Already in library")) },
        text = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ItemCoverBook(
                    url = duplicate.effectiveCoverUrl,
                    contentDescription = duplicate.effectiveTitle,
                    modifier = Modifier.width(56.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(duplicate.effectiveTitle, fontWeight = FontWeight.Bold)
                    Text(
                        "$sourceName · ${duplicate.totalCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onShowExisting) {
                    Text(
                        if (duplicate.mediaType == MediaType.ANIME) {
                            stringRes("action_show_anime", "Show anime")
                        } else {
                            stringRes("action_show_manga", "Show manga")
                        },
                    )
                }
                TextButton(onClick = onMigrate) {
                    Text(stringRes("label_migration", "Migrate"))
                }
            }
        },
        confirmButton = {
            Button(onClick = onAddAnyway) {
                Text(stringRes("desktop_add_anyway", "Add anyway"))
            }
        },
    )
}
