package eu.kanade.presentation.history.components.card

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.HistoryRow
import eu.kanade.domain.history.segmentPosition
import eu.kanade.domain.history.summary
import eu.kanade.domain.history.visibleEpisodes
import eu.kanade.presentation.history.HistoryActions
import eu.kanade.presentation.history.HistorySelectionState
import eu.kanade.presentation.history.components.HistorySwipeToRemove
import eu.kanade.presentation.history.components.rememberViewedTime
import java.time.format.DateTimeFormatter

private val CardShape = RoundedCornerShape(24.dp)

/** Everything opened from one title on one day: artwork, cover and summary on top, the episodes as a segmented list. */
@Composable
fun HistoryTitleCard(
    row: HistoryRow,
    media: HistoryMedia,
    timeFormatter: DateTimeFormatter,
    actions: HistoryActions,
    selection: HistorySelectionState,
    onOpenTitleMenu: () -> Unit,
    onOpenEntryMenu: (HistoryEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val episodes = remember(row, expanded) { row.visibleEpisodes(expanded) }
    val summary = historySummaryText(remember(row) { row.summary() }, media, timeFormatter)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .animateContentSize()
            .padding(bottom = if (episodes.isToggleable) 4.dp else 12.dp),
    ) {
        HistoryTitleHeader(
            entry = row.latest,
            summary = summary,
            selected = selection.isSelected(row.entryIds),
            onClick = {
                if (selection.isActive) selection.toggle(row.entryIds) else actions.onClickCover(row.latest)
            },
            onSelect = { selection.toggle(row.entryIds) },
            onOpenMenu = onOpenTitleMenu,
        )
        Column(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            episodes.shown.forEachIndexed { index, entry ->
                val shape = segmentShape(segmentPosition(index, episodes.shown.size))
                // Keyed so a removed row's swipe state isn't handed to the row that takes its place.
                key(entry.historyId) {
                    HistorySwipeToRemove(
                        onRemove = { actions.onRemove(listOf(entry.historyId)) },
                        enabled = !selection.isActive,
                        shape = shape,
                    ) {
                        HistoryEpisodeRow(
                            entry = entry,
                            viewedTime = rememberViewedTime(entry, timeFormatter),
                            media = media,
                            shape = shape,
                            isLatest = index == 0,
                            actions = actions,
                            selection = selection,
                            onOpenMenu = { onOpenEntryMenu(entry) },
                        )
                    }
                }
            }
        }
        if (episodes.isToggleable) {
            HistoryEpisodesToggle(
                expanded = expanded,
                hiddenCount = episodes.hiddenCount,
                onToggle = { expanded = !expanded },
            )
        }
    }
}
