package eu.kanade.presentation.history.components.compact

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.domain.history.progressState
import eu.kanade.presentation.history.HistoryActions
import eu.kanade.presentation.history.HistorySelectionState
import eu.kanade.presentation.history.components.HistoryThumbnail
import eu.kanade.presentation.history.itemTitle
import java.time.format.DateTimeFormatter

/** An older episode of the same title and day: its progress goes under the cover and its text under the title. */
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
            .heightIn(min = 52.dp)
            .padding(start = 8.dp, top = 6.dp, end = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(modifier = Modifier.width(CoverWidth), contentAlignment = Alignment.Center) {
            HistoryProgressRing(state = entry.progressState(media))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CompactTextSpacing)) {
            Text(
                text = media.itemTitle(entry),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
            CompactStatus(entry = entry, media = media, timeFormatter = timeFormatter)
        }
        HistoryThumbnail(entry.previewUrl, modifier = Modifier.width(64.dp))
        if (!selection.isActive) {
            RemoveEpisodeButton(onClick = { actions.onRemove(listOf(entry.historyId)) })
        }
    }
}
