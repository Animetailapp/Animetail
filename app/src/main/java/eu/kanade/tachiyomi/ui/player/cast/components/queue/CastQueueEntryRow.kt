package eu.kanade.tachiyomi.ui.player.cast.components.queue

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

enum class CastQueueStage { PLAYED, REMOVED, CURRENT, UPCOMING }

/**
 * A queue video with its stage. Tapping a played or upcoming one plays it; the actions given
 * are in its menu, the ones left null aren't.
 */
@Composable
internal fun CastQueueEntryRow(
    entry: CastQueueEntry,
    stage: CastQueueStage,
    modifier: Modifier = Modifier,
    number: Int? = null,
    onPlay: (() -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onRequeue: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    onForget: (() -> Unit)? = null,
) {
    val inHistory = stage == CastQueueStage.PLAYED || stage == CastQueueStage.REMOVED
    val current = stage == CastQueueStage.CURRENT
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (current) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        contentColor = if (current) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
    ) {
        Row(
            modifier = Modifier
                .then(if (onPlay != null) Modifier.clickable(onClick = onPlay) else Modifier)
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .alpha(if (inHistory) HISTORY_ALPHA else 1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CastQueueThumbnail(imageUrl = entry.imageUrl, stage = stage, number = number, failed = entry.failed)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(
                        if (entry.failed) TLMR.strings.cast_queue_failed_label else stage.label(number),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (entry.failed) {
                        MaterialTheme.colorScheme.error
                    } else if (inHistory) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
                Text(
                    text = entry.episode,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                entry.series?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val menuActions = listOfNotNull(
                onPlay?.let {
                    if (inHistory) {
                        RowAction(Icons.Default.Replay, TLMR.strings.cast_play_again, it)
                    } else {
                        RowAction(Icons.Default.PlayArrow, TLMR.strings.cast_queue_play_now, it)
                    }
                },
                onMoveUp?.let { RowAction(Icons.Default.KeyboardArrowUp, TLMR.strings.cast_move_up, it) },
                onMoveDown?.let { RowAction(Icons.Default.KeyboardArrowDown, TLMR.strings.cast_move_down, it) },
                onRequeue?.let {
                    RowAction(Icons.AutoMirrored.Filled.PlaylistAdd, TLMR.strings.cast_queue_add_again, it)
                },
                onRemove?.let { RowAction(Icons.Default.Close, TLMR.strings.cast_remove_from_queue, it) },
                onForget?.let { RowAction(Icons.Default.DeleteOutline, TLMR.strings.cast_queue_forget, it) },
            )
            if (menuActions.isNotEmpty()) RowActionsMenu(menuActions)
        }
    }
}

private class RowAction(val icon: ImageVector, val label: StringResource, val onClick: () -> Unit)

// One menu instead of a row of buttons leaves the titles the whole width.
@Composable
private fun RowActionsMenu(actions: List<RowAction>) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(TLMR.strings.cast_queue_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            actions.forEach { action ->
                DropdownMenuItem(
                    text = { Text(stringResource(action.label)) },
                    leadingIcon = { Icon(action.icon, contentDescription = null) },
                    onClick = {
                        expanded = false
                        action.onClick()
                    },
                )
            }
        }
    }
}

private fun CastQueueStage.label(number: Int?): StringResource = when {
    this == CastQueueStage.PLAYED -> TLMR.strings.cast_queue_played_label
    this == CastQueueStage.REMOVED -> TLMR.strings.cast_queue_removed_label
    this == CastQueueStage.CURRENT -> TLMR.strings.cast_status_playing
    number == 1 -> TLMR.strings.cast_queue_next
    else -> TLMR.strings.cast_queue_waiting
}

private const val HISTORY_ALPHA = 0.6f
