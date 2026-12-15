package eu.kanade.tachiyomi.ui.player.cast

import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.framework.media.RemoteMediaClient

/**
 * The Google Cast receiver's queue in play order. The device's status only describes the videos
 * around the current one, and MediaQueue answers null for the others while it fetches them and
 * forgets everything when the media session changes. What was already seen is kept here, so played
 * videos stay in the queue. It must be cleared when the session ends.
 */
internal object GoogleCastQueueTracker {
    private val knownItems = mutableMapOf<Int, MediaQueueItem>()
    private var knownOrder = emptyList<Int>()

    fun items(client: RemoteMediaClient): List<MediaQueueItem> = track(
        deviceOrder = client.mediaQueue.itemIds.toList(),
        statusItems = client.mediaStatus?.queueItems.orEmpty(),
        playing = client.mediaInfo,
        fetch = client.mediaQueue::getItemAtIndex,
    )

    /**
     * @param deviceOrder the ids MediaQueue lists, empty while it loads them again.
     * @param fetch asks MediaQueue for the item at an index; null until it arrives.
     */
    fun track(
        deviceOrder: List<Int>,
        statusItems: List<MediaQueueItem>,
        playing: MediaInfo?,
        fetch: (index: Int) -> MediaQueueItem?,
    ): List<MediaQueueItem> {
        val describedItems = statusItems.filter { it.media != null }
        // A new queue may number its videos like the previous one did.
        if (describedItems.any { item -> knownItems[item.itemId]?.let { !it.plays(item.media) } == true }) clear()
        describedItems.forEach { knownItems[it.itemId] = it }

        if (deviceOrder.isEmpty()) {
            val sameQueue = statusItems.all { it.itemId in knownOrder } &&
                knownOrder.any { knownItems[it]?.plays(playing) == true }
            return if (sameQueue) knownOrder.mapNotNull(knownItems::get) else statusItems
        }
        knownOrder = deviceOrder
        knownItems.keys.retainAll(deviceOrder.toSet())
        return deviceOrder.mapIndexedNotNull { index, itemId ->
            knownItems[itemId] ?: fetch(index)?.also { knownItems[itemId] = it }
        }
    }

    /** The media of a queued video, even if the device's status no longer describes it. */
    fun mediaOf(itemId: Int): MediaInfo? = knownItems[itemId]?.media

    /**
     * The queue item that plays. Between two videos the status may name none, or one that isn't
     * in the queue, so it is then told by what loads or by its media.
     */
    fun currentItemId(client: RemoteMediaClient): Int? {
        val status = client.mediaStatus ?: return null
        return currentItemId(status.currentItemId, status.loadingItemId, client.mediaInfo)
    }

    fun currentItemId(reportedId: Int, loadingId: Int, playing: MediaInfo?): Int =
        listOf(reportedId, loadingId).firstOrNull { it in knownOrder }
            ?: knownOrder.firstOrNull { knownItems[it]?.plays(playing) == true }
            ?: reportedId

    /** The id of the video [offset] places after [itemId], known even before its details arrive. */
    fun neighborOf(itemId: Int?, offset: Int): Int? {
        val index = knownOrder.indexOf(itemId)
        return if (index < 0) null else knownOrder.getOrNull(index + offset)
    }

    fun clear() {
        knownItems.clear()
        knownOrder = emptyList()
    }

    private fun MediaQueueItem.plays(other: MediaInfo?): Boolean =
        other != null && media?.contentId == other.contentId
}
