package eu.kanade.presentation.history.components.compact

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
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
import eu.kanade.domain.history.progressFraction
import eu.kanade.domain.history.progressState
import eu.kanade.presentation.history.HistoryActions
import eu.kanade.presentation.history.HistorySelectionState
import eu.kanade.presentation.history.components.HistoryProgressBar
import eu.kanade.presentation.history.components.card.HistoryEpisodeTrailing
import eu.kanade.presentation.history.components.progressText
import eu.kanade.presentation.history.components.rememberViewedTime
import eu.kanade.presentation.history.components.supportingLine
import eu.kanade.presentation.history.finishedLabel
import eu.kanade.presentation.history.itemLabel
import eu.kanade.presentation.history.itemTitle
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import java.time.format.DateTimeFormatter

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
        horizontalArrangement = Arrangement.spacedBy(12.dp),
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
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            CompactStatus(entry, media, timeFormatter, itemLabel = media.itemLabel(entry))
        }
        if (row.entries.size > 1) {
            OlderEpisodesButton(count = row.entries.size - 1, expanded = expanded, onClick = onToggleExpanded)
        }
        HistoryEpisodeTrailing(
            state = entry.progressState(media),
            isLatest = false,
            onResume = { actions.onClickResume(entry) },
        )
    }
}

/** An older episode of the same title and day, lined up with the title above it. */
@Composable
internal fun HistoryCompactEpisode(
    entry: HistoryEntry,
    media: HistoryMedia,
    timeFormatter: DateTimeFormatter,
    actions: HistoryActions,
    selection: HistorySelectionState,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableRow(selection, listOf(entry.historyId)) { actions.onClickResume(entry) }
            .heightIn(min = 48.dp)
            .padding(start = 60.dp, top = 6.dp, end = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = media.itemTitle(entry),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
            CompactStatus(entry = entry, media = media, timeFormatter = timeFormatter)
        }
        HistoryEpisodeTrailing(
            state = entry.progressState(media),
            isLatest = false,
            onResume = { actions.onClickResume(entry) },
        )
    }
}

@Composable
private fun CompactStatus(
    entry: HistoryEntry,
    media: HistoryMedia,
    timeFormatter: DateTimeFormatter,
    itemLabel: String? = null,
) {
    val state = entry.progressState(media)
    val status = if (state == HistoryProgressState.Finished) media.finishedLabel() else media.progressText(entry)
    Text(
        text = supportingLine(itemLabel, rememberViewedTime(entry, timeFormatter), status),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    state.progressFraction()?.let {
        HistoryProgressBar(
            fraction = it,
            modifier = Modifier.padding(top = 6.dp),
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
    }
}

@Composable
private fun CompactCover(entry: HistoryEntry, selected: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(modifier = Modifier.clip(CoverShape).then(modifier), contentAlignment = Alignment.Center) {
        AsyncImage(
            model = entry.coverData,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(width = 40.dp, height = 56.dp).background(colors.surfaceContainerHighest),
        )
        if (selected) {
            Box(
                modifier = Modifier.matchParentSize().background(colors.primary.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = Icons.Rounded.Check, contentDescription = null, tint = colors.onPrimary)
            }
        }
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
    TextButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = label }) {
        Text("+$count")
        Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = null,
            modifier = Modifier.size(18.dp).rotate(chevronRotation),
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
