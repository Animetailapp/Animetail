package eu.kanade.tachiyomi.ui.player.cast.components.google

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.framework.media.MediaQueue
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.cast.GoogleCastQueueHistory
import eu.kanade.tachiyomi.ui.player.cast.GoogleCastQueueTracker
import eu.kanade.tachiyomi.ui.player.cast.GoogleCastStoppedQueue
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueEntry
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueSnapshot

/** The receiver's queue split around what plays, kept in step with the device's status. */
@Composable
internal fun rememberGoogleCastQueue(client: RemoteMediaClient?, castManager: CastManager): CastQueueSnapshot {
    val items by castManager.queueItems.collectAsState()
    val removed by GoogleCastQueueHistory.removed.collectAsState()
    val failedItemIds by GoogleCastQueueHistory.failedItemIds.collectAsState()
    val stopped by GoogleCastStoppedQueue.stopped.collectAsState()
    var currentItemId by remember { mutableStateOf(client?.let(GoogleCastQueueTracker::currentItemId)) }
    var currentMedia by remember { mutableStateOf(client?.mediaInfo) }

    fun refresh() {
        castManager.updateQueueItems()
        currentItemId = client?.let(GoogleCastQueueTracker::currentItemId)
        currentMedia = client?.mediaInfo
    }

    // Only the device's own announcements refresh it: MediaQueue reports the items it fetches late.
    DisposableEffect(client) {
        val callback = object : RemoteMediaClient.Callback() {
            override fun onStatusUpdated() = refresh()
            override fun onQueueStatusUpdated() = refresh()
            override fun onMetadataUpdated() = refresh()
        }
        val queueCallback = object : MediaQueue.Callback() {
            override fun mediaQueueChanged() = refresh()
            override fun itemsUpdatedAtIndexes(indexes: IntArray) = refresh()
        }
        client?.registerCallback(callback)
        client?.mediaQueue?.registerCallback(queueCallback)
        client?.requestStatus()
        refresh()
        onDispose {
            client?.unregisterCallback(callback)
            client?.mediaQueue?.unregisterCallback(queueCallback)
        }
    }
    val queue = stopped?.let { googleCastQueue(it.items, it.currentItemId, it.media) }
        ?: googleCastQueue(items, currentItemId, currentMedia)
    return queue
        .copy(removed = removed.map { it.media.toEntry(it.itemId, queueIndex = -1) })
        .withFailed(failedItemIds)
}

/**
 * Splits the receiver's [items] at [currentItemId]. A video loaded on its own isn't in the queue,
 * so [currentMedia] stands for it and everything queued is still to play.
 */
internal fun googleCastQueue(
    items: List<MediaQueueItem>,
    currentItemId: Int?,
    currentMedia: MediaInfo?,
): CastQueueSnapshot {
    val currentIndex = items.indexOfFirst { it.itemId == currentItemId }
    val queue = CastQueueSnapshot.split(items, currentIndex) { item, index -> item.media.toEntry(item.itemId, index) }
    if (currentIndex >= 0 || currentMedia == null) return queue
    return queue.copy(current = currentMedia.toEntry(id = currentItemId ?: STANDALONE_ID, queueIndex = -1))
}

private fun MediaInfo?.toEntry(id: Int, queueIndex: Int): CastQueueEntry {
    val metadata = this?.metadata
    val series = metadata?.getString(MediaMetadata.KEY_TITLE)
    val episode = metadata?.getString(MediaMetadata.KEY_SUBTITLE)
    return CastQueueEntry(
        id = id,
        queueIndex = queueIndex,
        episode = episode ?: series.orEmpty(),
        series = series.takeIf { episode != null },
        imageUrl = metadata?.images?.firstOrNull()?.url?.toString(),
    )
}

private const val STANDALONE_ID = -1
