package eu.kanade.tachiyomi.ui.history

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * History rows that were swiped away but are not deleted from the database yet.
 *
 * They stay hidden from the list while the undo snackbar is visible. Undoing releases them untouched;
 * otherwise the caller deletes them and then releases them, so a row never reappears between the two.
 */
class PendingHistoryRemoval {

    private val hidden = MutableStateFlow<Set<Long>>(emptySet())
    val hiddenIds: StateFlow<Set<Long>> = hidden.asStateFlow()

    fun hide(historyIds: Collection<Long>) {
        hidden.update { it + historyIds }
    }

    fun release(historyIds: Collection<Long>) {
        hidden.update { it - historyIds.toSet() }
    }
}
