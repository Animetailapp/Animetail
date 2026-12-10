package eu.kanade.presentation.entries.anime.components.cast

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.cast.CastSendMode
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** Shows the play now or queue choice while [state] has episodes waiting for it. */
@Composable
fun CastSendDialog(state: CastSendState) {
    val pending = state.pending ?: return
    CastSendDialog(
        episodesLabel = pending.episodes.singleOrNull()?.name
            ?: stringResource(TLMR.strings.cast_send_episodes_summary, pending.episodes.size),
        onConfirm = state::confirm,
        onDismissRequest = state::dismiss,
    )
}

@Composable
private fun CastSendDialog(
    episodesLabel: String,
    onConfirm: (CastSendMode, Boolean) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var rememberChoice by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Column {
                Text(stringResource(TLMR.strings.cast_send_title))
                Text(
                    text = episodesLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CastSendOption(
                    label = stringResource(TLMR.strings.cast_send_play_now),
                    description = stringResource(TLMR.strings.cast_send_play_now_summary),
                    icon = { Icon(Icons.Outlined.PlayArrow, contentDescription = null) },
                    onClick = { onConfirm(CastSendMode.PLAY_NOW, rememberChoice) },
                )
                CastSendOption(
                    label = stringResource(TLMR.strings.cast_send_add_to_queue),
                    description = stringResource(TLMR.strings.cast_send_add_to_queue_summary),
                    icon = { Icon(Icons.AutoMirrored.Outlined.PlaylistAdd, contentDescription = null) },
                    onClick = { onConfirm(CastSendMode.ADD_TO_QUEUE, rememberChoice) },
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                RememberChoiceRow(checked = rememberChoice, onCheckedChange = { rememberChoice = it })
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(MR.strings.action_cancel))
            }
        },
    )
}

@Composable
private fun RememberChoiceRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.padding(end = 12.dp))
        Column {
            Text(stringResource(TLMR.strings.cast_send_remember), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(TLMR.strings.cast_send_remember_summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
