package eu.kanade.tachiyomi.ui.player.cast.components.queue

import androidx.compose.runtime.Immutable

/**
 * One video of a cast queue, as the queue sheet shows it.
 *
 * @property queueIndex where it sits in the receiver's whole queue, or -1 when the queue doesn't list it.
 */
@Immutable
data class CastQueueEntry(
    val id: Int,
    val queueIndex: Int,
    val episode: String,
    val series: String?,
    val imageUrl: String?,
    /** The receiver couldn't play it. */
    val failed: Boolean = false,
)

/** A cast queue split around the video that plays: what already played, what plays and what follows. */
@Immutable
data class CastQueueSnapshot(
    val played: List<CastQueueEntry> = emptyList(),
    val current: CastQueueEntry? = null,
    val upcoming: List<CastQueueEntry> = emptyList(),
    /** Videos taken out of the queue, newest first, so a mistaken removal can be undone. */
    val removed: List<CastQueueEntry> = emptyList(),
) {
    val isEmpty: Boolean get() = played.isEmpty() && current == null && upcoming.isEmpty() && removed.isEmpty()

    /** Marks the entries whose id is in [failedIds] as videos the receiver couldn't play. */
    fun withFailed(failedIds: Set<Int>): CastQueueSnapshot {
        if (failedIds.isEmpty()) return this
        fun List<CastQueueEntry>.marked() = map { if (it.id in failedIds) it.copy(failed = true) else it }
        return copy(
            played = played.marked(),
            current = current?.let { if (it.id in failedIds) it.copy(failed = true) else it },
            upcoming = upcoming.marked(),
            removed = removed.marked(),
        )
    }

    /** How many videos the history lists: played and removed. */
    val historySize: Int get() = played.size + removed.size

    companion object {
        /**
         * Splits [items] at [currentIndex]. With nothing current (a negative index) every item
         * still has to play.
         */
        fun <T> split(
            items: List<T>,
            currentIndex: Int,
            toEntry: (item: T, index: Int) -> CastQueueEntry,
        ): CastQueueSnapshot {
            val entries = items.mapIndexed { index, item -> toEntry(item, index) }
            if (currentIndex !in entries.indices) return CastQueueSnapshot(upcoming = entries)
            return CastQueueSnapshot(
                played = entries.take(currentIndex),
                current = entries[currentIndex],
                upcoming = entries.drop(currentIndex + 1),
            )
        }
    }
}

/** What the queue sheet can ask of the backend that owns the queue. */
class CastQueueActions(
    /** Plays a played or upcoming video now. */
    val onPlay: (CastQueueEntry) -> Unit,
    /** Moves the entry to a new index of the whole queue. */
    val onMove: (entry: CastQueueEntry, queueIndex: Int) -> Unit,
    /** Takes an upcoming video out of the queue, into the history's removed ones. */
    val onRemove: (CastQueueEntry) -> Unit,
    /** Deletes a played or removed video from the history for good. */
    val onForget: (CastQueueEntry) -> Unit,
    /** Puts a played video at the end of the queue to watch it again. */
    val onRequeue: (CastQueueEntry) -> Unit,
    /** Puts a removed video back at the end of the queue. */
    val onRestore: (CastQueueEntry) -> Unit,
    /** Plays a removed video now, back in the queue right after the current one. */
    val onPlayRemoved: (CastQueueEntry) -> Unit,
)
