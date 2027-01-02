package eu.kanade.presentation.history.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.inPlaybackOrder
import eu.kanade.presentation.history.HistoryActions
import eu.kanade.presentation.history.HistorySelectionState
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

private val BarShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

/** What can be done with the selected rows. Each action ends the selection, casting once the episodes were sent. */
@Composable
fun HistorySelectionBar(
    selection: HistorySelectionState,
    media: HistoryMedia,
    actions: HistoryActions,
    bottomInset: Dp,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = selection.isActive,
        modifier = modifier,
        enter = expandVertically(expandFrom = Alignment.Top),
        exit = shrinkVertically(shrinkTowards = Alignment.Top),
    ) {
        Surface(shape = BarShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 8.dp + bottomInset)) {
                SelectionCount(selection)
                Row(modifier = Modifier.fillMaxWidth()) {
                    SelectionActions(selection, media, actions, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SelectionCount(selection: HistorySelectionState) {
    val count = selection.entries.size
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = selection::clear) {
            Icon(Icons.Outlined.Close, stringResource(MR.strings.action_cancel))
        }
        Text(
            text = pluralStringResource(TLMR.plurals.history_selected_count, count, count),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
        )
        IconButton(onClick = selection::selectAll) {
            Icon(Icons.Outlined.SelectAll, stringResource(MR.strings.action_select_all))
        }
    }
}

@Composable
private fun SelectionActions(
    selection: HistorySelectionState,
    media: HistoryMedia,
    actions: HistoryActions,
    itemModifier: Modifier,
) {
    val entries = selection.entries
    actions.onPlaySelected?.let { play ->
        SelectionAction(Icons.Outlined.PlayArrow, stringResource(TLMR.strings.history_play_selected), itemModifier) {
            play(entries.inPlaybackOrder())
            selection.clear()
        }
    }
    actions.onCastSelected?.let { cast ->
        SelectionAction(Icons.Outlined.Cast, stringResource(TLMR.strings.action_cast), itemModifier) {
            cast(entries.inPlaybackOrder(), selection::clear)
        }
    }
    SelectionAction(
        icon = Icons.Outlined.DoneAll,
        label = when (media) {
            HistoryMedia.Anime -> stringResource(AYMR.strings.action_mark_as_seen)
            HistoryMedia.Manga -> stringResource(MR.strings.action_mark_as_read)
        },
        modifier = itemModifier,
        enabled = entries.any { !it.isSeen },
    ) {
        entries.filterNot { it.isSeen }
            .groupBy({ it.titleId }, { it.itemId })
            .forEach { (titleId, itemIds) -> actions.onMarkSeen(titleId, itemIds.distinct()) }
        selection.clear()
    }
    SelectionAction(Icons.Outlined.Delete, stringResource(MR.strings.action_delete), itemModifier) {
        actions.onRemove(entries.map { it.historyId })
        selection.clear()
    }
}

@Composable
private fun SelectionAction(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = color)
        Text(
            text = label,
            modifier = Modifier.padding(top = 4.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
    }
}
