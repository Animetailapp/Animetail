package eu.kanade.presentation.history.components.compact

import androidx.compose.foundation.layout.Arrangement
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
import eu.kanade.presentation.history.components.rememberViewedTime
import eu.kanade.presentation.history.itemTitle
import java.time.format.DateTimeFormatter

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
            .padding(start = 60.dp, top = 4.dp, end = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HistoryThumbnail(entry.previewUrl, modifier = Modifier.width(64.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = media.itemTitle(entry),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
            CompactStatus(entry = entry, media = media, viewedTime = rememberViewedTime(entry, timeFormatter))
        }
        HistoryProgressRing(state = entry.progressState(media))
    }
}
