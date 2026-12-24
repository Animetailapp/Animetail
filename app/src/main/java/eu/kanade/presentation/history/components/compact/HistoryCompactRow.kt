package eu.kanade.presentation.history.components.compact

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.HistoryProgressState
import eu.kanade.domain.history.HistoryRow
import eu.kanade.domain.history.progressState
import eu.kanade.presentation.history.HistoryActions
import eu.kanade.presentation.history.HistorySelectionState
import eu.kanade.presentation.history.components.HistorySelectedMark
import eu.kanade.presentation.history.components.progressText
import eu.kanade.presentation.history.components.rememberViewedTime
import eu.kanade.presentation.history.components.supportingLine
import eu.kanade.presentation.history.finishedLabel
import eu.kanade.presentation.history.itemTitle
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import java.time.format.DateTimeFormatter

internal val CoverWidth = 50.dp
internal val CompactTextSpacing = 4.dp
private val CoverShape = RoundedCornerShape(8.dp)

/** Cover, title and where the latest episode was left. The cover opens the title and the rest resumes. */
@Composable
internal fun HistoryCompactRow(
    row: HistoryRow,
    media: HistoryMedia,
    timeFormatter: DateTimeFormatter,
    actions: HistoryActions,
    selection: HistorySelectionState,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onOpenMenu: () -> Unit,
) {
    val entry = row.latest
    val selected = selection.isSelected(row.entryIds)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableRow(selection, row.entryIds) { actions.onClickResume(entry) }
            .padding(start = 8.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CompactCover(
            entry = entry,
            selected = selected,
            modifier = Modifier.combinedClickable(
                onClickLabel = stringResource(MR.strings.history_open_details),
                onLongClickLabel = stringResource(MR.strings.action_menu),
                onClick = {
                    if (selection.isActive) selection.toggle(row.entryIds) else actions.onClickCover(entry)
                },
                onLongClick = onOpenMenu,
            ),
        )
        Column(
            modifier = Modifier.weight(1f).padding(start = 4.dp),
            verticalArrangement = Arrangement.spacedBy(CompactTextSpacing),
        ) {
            Text(
                text = entry.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            // A movie without a number is named after its title, which is already above
            val itemTitle = media.itemTitle(entry).takeIf { it != entry.title }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemTitle?.let {
                    Text(
                        text = it,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (row.entries.size > 1) {
                    OlderEpisodesButton(row.entries.size - 1, expanded, onToggleExpanded)
                }
            }
            CompactStatus(entry = entry, media = media, timeFormatter = timeFormatter)
        }
        if (!selection.isActive) {
            if (entry.isInLibrary) {
                RemoveEpisodeButton(onClick = { actions.onRemove(listOf(entry.historyId)) })
            } else {
                AddToLibraryButton(onClick = { actions.onClickFavorite(entry) })
            }
        }
        HistoryProgressRing(state = entry.progressState(media))
    }
}

@Composable
internal fun CompactStatus(
    entry: HistoryEntry,
    media: HistoryMedia,
    timeFormatter: DateTimeFormatter,
) {
    val state = entry.progressState(media)
    val status = if (state == HistoryProgressState.Finished) media.finishedLabel() else media.progressText(entry)
    Text(
        text = supportingLine(rememberViewedTime(entry, timeFormatter), status),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun CompactCover(entry: HistoryEntry, selected: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(modifier = Modifier.clip(CoverShape).then(modifier), contentAlignment = Alignment.Center) {
        AsyncImage(
            model = entry.coverData,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(width = CoverWidth, height = 70.dp).background(colors.surfaceContainerHighest),
        )
        if (selected) HistorySelectedMark()
    }
}

@Composable
private fun OlderEpisodesButton(count: Int, expanded: Boolean, onClick: () -> Unit) {
    val chevronRotation by animateFloatAsState(if (expanded) 180f else 0f, label = "olderEpisodes")
    val label = if (expanded) {
        stringResource(MR.strings.history_show_less)
    } else {
        stringResource(MR.strings.history_show_more, count)
    }
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick)
            .padding(start = 10.dp, top = 2.dp, end = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "+$count",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelMedium,
        )
        Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = null,
            modifier = Modifier.size(16.dp).rotate(chevronRotation),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

/** Tapping resumes, or picks the row while selecting; holding starts the selection. */
@Composable
internal fun Modifier.selectableRow(
    selection: HistorySelectionState,
    historyIds: List<Long>,
    onResume: () -> Unit,
): Modifier {
    val isSelected = selection.isSelected(historyIds)
    return semantics { if (selection.isActive) selected = isSelected }
        .combinedClickable(
            onClickLabel = stringResource(
                if (selection.isActive) TLMR.strings.history_select else MR.strings.action_resume,
            ),
            onLongClickLabel = stringResource(TLMR.strings.history_select),
            onClick = { if (selection.isActive) selection.toggle(historyIds) else onResume() },
            onLongClick = { selection.toggle(historyIds) },
        )
}
