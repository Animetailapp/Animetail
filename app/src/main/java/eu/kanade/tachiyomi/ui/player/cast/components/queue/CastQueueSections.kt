package eu.kanade.tachiyomi.ui.player.cast.components.queue

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.Modifier
import tachiyomi.i18n.tail.TLMR

/**
 * The queue in play order: the history of played and removed videos (folded unless
 * [showHistory]), the current one and the upcoming ones numbered from the next.
 */
internal fun LazyListScope.castQueueSections(
    queue: CastQueueSnapshot,
    actions: CastQueueActions,
    showHistory: Boolean,
    onToggleHistory: () -> Unit,
) {
    item(key = "queue-summary") { CastQueueSummary(queue) }

    if (queue.historySize > 0) {
        item(key = "history-header") {
            CastQueueSectionHeader(
                title = TLMR.strings.cast_queue_history,
                count = queue.historySize,
                expanded = showHistory,
                onToggle = onToggleHistory,
            )
        }
        if (showHistory) {
            itemsIndexed(queue.played, key = { _, entry -> "played-${entry.id}" }) { _, entry ->
                CastQueueEntryRow(
                    entry = entry,
                    stage = CastQueueStage.PLAYED,
                    onPlay = { actions.onPlay(entry) },
                    onRequeue = { actions.onRequeue(entry) },
                    onForget = { actions.onForget(entry) },
                    modifier = Modifier.animateItem(),
                )
            }
            itemsIndexed(queue.removed, key = { _, entry -> "removed-${entry.id}" }) { _, entry ->
                CastQueueEntryRow(
                    entry = entry,
                    stage = CastQueueStage.REMOVED,
                    onPlay = { actions.onPlayRemoved(entry) },
                    onRequeue = { actions.onRestore(entry) },
                    onForget = { actions.onForget(entry) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }

    queue.current?.let { current ->
        item(key = "current-header") { CastQueueSectionHeader(title = TLMR.strings.cast_queue_now_playing) }
        item(key = "current-${current.id}") {
            CastQueueEntryRow(entry = current, stage = CastQueueStage.CURRENT, modifier = Modifier.animateItem())
        }
    }

    if (queue.upcoming.isNotEmpty()) {
        item(key = "upcoming-header") {
            CastQueueSectionHeader(title = TLMR.strings.cast_up_next, count = queue.upcoming.size)
        }
        itemsIndexed(queue.upcoming, key = { _, entry -> "upcoming-${entry.id}" }) { index, entry ->
            CastQueueEntryRow(
                entry = entry,
                stage = CastQueueStage.UPCOMING,
                number = index + 1,
                onPlay = { actions.onPlay(entry) },
                onMoveUp = { actions.onMove(entry, entry.queueIndex - 1) }.takeIf { index > 0 },
                onMoveDown = {
                    actions.onMove(entry, entry.queueIndex + 1)
                }.takeIf { index < queue.upcoming.lastIndex },
                onRemove = { actions.onRemove(entry) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}
