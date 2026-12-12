package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.lazy.LazyListScope
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueActions
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueEntry
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueSnapshot
import eu.kanade.tachiyomi.ui.player.cast.components.queue.castQueueSections
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastItem
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastQueue

/** The direct cast queue in play order, for any lazy list that shows it. */
internal fun LazyListScope.castQueue(controls: DirectCastControls, showHistory: Boolean, onToggleHistory: () -> Unit) {
    castQueueSections(
        queue = controls.uiState.queue,
        actions = CastQueueActions(
            onPlay = { controls.playFromQueue(it.id) },
            onMove = { entry, index -> controls.moveInQueue(entry.id, index) },
            onRemove = { controls.removeFromQueue(it.id) },
            onForget = { controls.forget(it.id) },
            onRequeue = { controls.requeue(it.id) },
            onRestore = { controls.restoreToQueue(it.id) },
            onPlayRemoved = { controls.playRemoved(it.id) },
        ),
        showHistory = showHistory,
        onToggleHistory = onToggleHistory,
    )
}

internal fun DirectCastQueue.snapshot(): CastQueueSnapshot =
    CastQueueSnapshot.split(items, currentIndex) { item, index -> item.toEntry(index, item.id in failedIds) }
        .copy(removed = removed.map { it.toEntry(queueIndex = -1, failed = it.id in failedIds) })

private fun DirectCastItem.toEntry(queueIndex: Int, failed: Boolean) = CastQueueEntry(
    id = id,
    queueIndex = queueIndex,
    episode = subtitle ?: title.orEmpty(),
    series = title.takeIf { subtitle != null },
    imageUrl = imageUrl,
    failed = failed,
)
