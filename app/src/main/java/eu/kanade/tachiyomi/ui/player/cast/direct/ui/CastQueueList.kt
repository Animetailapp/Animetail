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
        actions = controls.queueActions(),
        showHistory = showHistory,
        onToggleHistory = onToggleHistory,
    )
}

internal fun DirectCastControls.queueActions() = CastQueueActions(
    onPlay = { playFromQueue(it.id) },
    onMove = { entry, index -> moveInQueue(entry.id, index) },
    onRemove = { removeFromQueue(it.id) },
    onForget = { forget(it.id) },
    onRequeue = { requeue(it.id) },
    onRestore = { restoreToQueue(it.id) },
    onPlayRemoved = { playRemoved(it.id) },
)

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
