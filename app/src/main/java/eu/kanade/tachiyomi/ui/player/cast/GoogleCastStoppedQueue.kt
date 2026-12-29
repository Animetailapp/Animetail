package eu.kanade.tachiyomi.ui.player.cast

import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaLoadRequestData
import com.google.android.gms.cast.MediaQueueData
import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * What a Google Cast receiver played when the user stopped it, or when it finished the last video.
 * Either way the receiver drops its whole queue, so the queue is kept here, shared by every cast
 * screen, until Play loads it back.
 */
object GoogleCastStoppedQueue {

    /**
     * @property items the receiver's queue, played and upcoming videos alike.
     * @property currentItemId the queue item that was playing, absent for a video loaded on its own.
     * @property repeatMode one of the `MediaStatus.REPEAT_MODE_*` values the queue was set to.
     * @property finished the receiver played to the end on its own, rather than being stopped.
     */
    data class Stopped(
        val media: MediaInfo,
        val positionMs: Long,
        val items: List<MediaQueueItem>,
        val currentItemId: Int?,
        val repeatMode: Int = MediaStatus.REPEAT_MODE_REPEAT_OFF,
        val finished: Boolean = false,
    ) {
        /** The same queue set to play [itemId] from [positionMs], or null if it isn't there. */
        fun startingAt(itemId: Int, positionMs: Long): Stopped? {
            val item = items.firstOrNull { it.itemId == itemId } ?: return null
            return copy(media = item.media ?: return null, positionMs = positionMs, currentItemId = itemId)
        }

        /** The videos after the one that was playing. */
        val upcoming: List<MediaQueueItem>
            get() = items.drop(items.indexOfFirst { it.itemId == currentItemId } + 1)

        /** The same queue with [media] in place of the video that was playing, whose link no longer works. */
        fun withCurrentMedia(media: MediaInfo): Stopped {
            val index = items.indexOfFirst { it.itemId == currentItemId }
            if (index < 0) return copy(media = media)
            // The SDK can't change the video of an item, and a new item has no id until it is loaded.
            val renewed = MediaQueueItem.Builder(media).setAutoplay(items[index].autoplay).build()
            return copy(
                media = media,
                items = items.toMutableList().apply { set(index, renewed) },
                currentItemId = renewed.itemId,
            )
        }

        /** The id of the video [offset] places after the one that was playing. */
        fun neighborOfCurrent(offset: Int): Int? {
            val index = items.indexOfFirst { it.itemId == currentItemId }
            return if (index < 0) null else items.getOrNull(index + offset)?.itemId
        }
    }

    private val _stopped = MutableStateFlow<Stopped?>(null)
    val stopped: StateFlow<Stopped?> = _stopped.asStateFlow()

    /** A Google Cast receiver, by the id its routes carry. */
    data class Device(val id: String, val name: String)

    private val _lostDevice = MutableStateFlow<Device?>(null)

    /** The device that played [stopped] until its session dropped; null while the user is the one who stopped it. */
    val lostDevice: StateFlow<Device?> = _lostDevice.asStateFlow()

    fun save(stopped: Stopped) {
        _stopped.value = stopped
    }

    /** Marks the kept queue as waiting for [device]. Does nothing without one. */
    fun loseDevice(device: Device) {
        if (_stopped.value != null) _lostDevice.value = device
    }

    /** A device is connected again, but the kept video still has to be loaded with Play. */
    fun deviceFound() {
        _lostDevice.value = null
    }

    fun clear() {
        _stopped.value = null
        _lostDevice.value = null
    }

    /** The queue [client] is playing right now, or null when it has no media. */
    fun snapshot(client: RemoteMediaClient, positionMs: Long, items: List<MediaQueueItem>): Stopped? {
        val media = client.mediaInfo ?: return null
        return Stopped(
            media = media,
            positionMs = positionMs,
            items = items,
            currentItemId = GoogleCastQueueTracker.currentItemId(client),
            repeatMode = client.mediaStatus?.queueRepeatMode ?: MediaStatus.REPEAT_MODE_REPEAT_OFF,
        )
    }

    /**
     * Loads [stopped] again, at the video and position it was stopped at. The receiver gives the
     * items new ids, so the old ones are dropped.
     */
    fun resumeRequest(stopped: Stopped, playbackRate: Double): MediaLoadRequestData {
        val startIndex = stopped.items.indexOfFirst { it.itemId == stopped.currentItemId }
        val request = MediaLoadRequestData.Builder()
            .setCurrentTime(stopped.positionMs)
            .setAutoplay(true)
            .setPlaybackRate(playbackRate)
        if (startIndex < 0) return request.setMediaInfo(stopped.media).build()
        val queue = MediaQueueData.Builder()
            .setItems(resumedItems(stopped.items, startIndex, stopped.positionMs))
            .setStartIndex(startIndex)
            .setStartTime(stopped.positionMs)
            .setRepeatMode(stopped.repeatMode)
            .build()
        return request.setQueueData(queue).build()
    }

    // The receiver moves an item's start time to where it left it, so a finished video would start
    // at its end again. The current video starts where it was stopped and the played ones from 0.
    private fun resumedItems(items: List<MediaQueueItem>, startIndex: Int, positionMs: Long): List<MediaQueueItem> {
        return items.mapIndexed { index, item ->
            val builder = MediaQueueItem.Builder(item).clearItemId()
            when {
                index == startIndex -> builder.setStartTime(positionMs / 1000.0)
                index < startIndex -> builder.setStartTime(0.0)
            }
            builder.build()
        }
    }
}
