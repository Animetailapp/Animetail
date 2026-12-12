package eu.kanade.tachiyomi.ui.player.cast.components.queue

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

/** The sheet's title with how many videos are left and played, or how the queue works when empty. */
@Composable
internal fun CastQueueSummary(queue: CastQueueSnapshot) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(stringResource(TLMR.strings.cast_queue_title), style = MaterialTheme.typography.titleLarge)
        Text(
            text = queueDescription(queue),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun queueDescription(queue: CastQueueSnapshot): String {
    if (queue.isEmpty) return stringResource(TLMR.strings.cast_queue_empty)
    val upcoming = if (queue.upcoming.isEmpty()) {
        stringResource(TLMR.strings.cast_queue_nothing_next)
    } else {
        pluralStringResource(TLMR.plurals.cast_queue_upcoming_count, queue.upcoming.size, queue.upcoming.size)
    }
    if (queue.historySize == 0) return upcoming
    val history = pluralStringResource(TLMR.plurals.cast_queue_history_count, queue.historySize, queue.historySize)
    return "$upcoming · $history"
}
