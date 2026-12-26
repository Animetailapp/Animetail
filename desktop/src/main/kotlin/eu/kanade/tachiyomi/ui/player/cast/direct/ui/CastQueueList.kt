package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueEntry
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueEntryRow
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueSectionHeader
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueSnapshot

@Composable
fun CastQueueList(
    snapshot: CastQueueSnapshot,
    onPlay: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        snapshot.current?.let { current ->
            item(key = "current-header") {
                CastQueueSectionHeader("Playing", 1)
            }
            item(key = "current-${current.id}") {
                CastQueueEntryRow(entry = current, isCurrent = true, onPlay = { onPlay(current.id) })
            }
        }
        if (snapshot.upcoming.isNotEmpty()) {
            item(key = "upcoming-header") {
                CastQueueSectionHeader("Up next", snapshot.upcoming.size)
            }
            items(snapshot.upcoming, key = { "upcoming-${it.id}" }) { entry: CastQueueEntry ->
                CastQueueEntryRow(
                    entry = entry,
                    isCurrent = false,
                    onPlay = { onPlay(entry.id) },
                    onRemove = { onRemove(entry.id) },
                )
            }
        }
    }
}
