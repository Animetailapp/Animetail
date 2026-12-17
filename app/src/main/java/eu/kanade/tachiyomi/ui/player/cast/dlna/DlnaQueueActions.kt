package eu.kanade.tachiyomi.ui.player.cast.dlna

import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueActions

/** What the shared queue sheet and list can ask of the DLNA queue. */
internal fun DlnaPlayback.queueActions() = CastQueueActions(
    onPlay = { playFromQueue(it.id) },
    onMove = { entry, index -> moveInQueue(entry.id, index) },
    onRemove = { removeFromQueue(it.id) },
    onForget = { forget(it.id) },
    onRequeue = { requeue(it.id) },
    onRestore = { restoreToQueue(it.id) },
    onPlayRemoved = { playRemoved(it.id) },
)
