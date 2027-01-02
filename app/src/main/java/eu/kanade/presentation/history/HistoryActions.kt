package eu.kanade.presentation.history

import androidx.compose.runtime.Immutable
import eu.kanade.domain.history.HistoryEntry

/** What the history screen can ask the rest of the app to do. */
@Immutable
data class HistoryActions(
    val onClickCover: (HistoryEntry) -> Unit,
    val onClickResume: (HistoryEntry) -> Unit,
    val onClickFavorite: (HistoryEntry) -> Unit,
    val onRemove: (historyIds: List<Long>) -> Unit,
    val onRemoveTitle: (titleId: Long) -> Unit,
    /** Marks the given episodes or chapters of a title as seen or read. */
    val onMarkSeen: (titleId: Long, itemIds: List<Long>) -> Unit,
    /** Sends the entry's next episode to a cast device; null where casting isn't available. */
    val onCast: ((HistoryEntry) -> Unit)? = null,
    /** Plays the given entries one after another; null where there is nothing to play. */
    val onPlaySelected: ((List<HistoryEntry>) -> Unit)? = null,
    /** Sends the given entries to a cast device and calls onDispatched once they were sent. */
    val onCastSelected: ((List<HistoryEntry>, onDispatched: () -> Unit) -> Unit)? = null,
)
