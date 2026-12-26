package eu.kanade.presentation.entries.anime

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes

@Composable
fun SeasonSettingsDialog(
    unseenOnly: Boolean,
    sortByTitle: Boolean,
    sortAsc: Boolean,
    onUnseenOnlyChange: (Boolean) -> Unit,
    onSortByTitleChange: (Boolean) -> Unit,
    onSortAscChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("desktop_season_settings", "Season settings")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onUnseenOnlyChange(!unseenOnly) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = unseenOnly, onCheckedChange = onUnseenOnlyChange)
                    Text(stringRes("action_filter_unseen", "Unseen only"))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !sortByTitle,
                        onClick = { onSortByTitleChange(false) },
                        label = { Text(stringRes("desktop_sort_number", "By number")) },
                    )
                    FilterChip(
                        selected = sortByTitle,
                        onClick = { onSortByTitleChange(true) },
                        label = { Text(stringRes("desktop_sort_alphabet", "Alphabetical")) },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onSortAscChange(!sortAsc) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = sortAsc, onCheckedChange = onSortAscChange)
                    Text(stringRes("action_sort", "Ascending"))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringRes("action_ok", "OK"))
            }
        },
    )
}
