package eu.kanade.tachiyomi.ui.player.cast

import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaLoadRequestData
import com.google.android.gms.cast.MediaQueueData
import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.MediaStatus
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
    )

    private val _stopped = MutableStateFlow<Stopped?>(null)
    val stopped: StateFlow<Stopped?> = _stopped.asStateFlow()

    fun save(stopped: Stopped) {
        _stopped.value = stopped
    }

    fun clear() {
        _stopped.value = null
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
            .setItems(stopped.items.map { MediaQueueItem.Builder(it).clearItemId().build() })
            .setStartIndex(startIndex)
            .setRepeatMode(stopped.repeatMode)
            .build()
        return request.setQueueData(queue).build()
    }
}
