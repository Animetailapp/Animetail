package eu.kanade.tachiyomi.ui.player.cast

import com.animetail.desktop.player.CastQueueItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pure JVM stopped-queue store matching Android's `GoogleCastStoppedQueue`.
 */
object GoogleCastStoppedQueue {
    data class Stopped(
        val currentItem: CastQueueItem,
        val positionMs: Long,
        val items: List<CastQueueItem>,
        val currentItemId: String?,
        val finished: Boolean = false,
    ) {
        fun startingAt(itemId: String): Stopped? {
            val item = items.firstOrNull { it.id == itemId } ?: return null
            return copy(currentItem = item, positionMs = 0L, currentItemId = itemId)
        }

        fun neighborOfCurrent(offset: Int): String? {
            val index = items.indexOfFirst { it.id == currentItemId }
            return if (index < 0) null else items.getOrNull(index + offset)?.id
        }
    }

    private val _stopped = MutableStateFlow<Stopped?>(null)
    val stopped: StateFlow<Stopped?> = _stopped.asStateFlow()

    fun save(stopped: Stopped) {
        _stopped.value = stopped
    }

    fun clear() {
        _stopped.value = null
    }
}
