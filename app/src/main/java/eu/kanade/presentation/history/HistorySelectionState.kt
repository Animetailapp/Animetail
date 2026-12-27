package eu.kanade.presentation.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import eu.kanade.domain.history.HistoryContent
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.allEntries
import eu.kanade.domain.history.selectedEntries
import eu.kanade.domain.history.toggled

/** Rows picked in the history. Entries that leave [content] stop counting, so it never acts on something not shown. */
@Stable
class HistorySelectionState {
    private var ids by mutableStateOf(emptySet<Long>())
    internal var content by mutableStateOf<HistoryContent?>(null)

    val entries: List<HistoryEntry> get() = content?.selectedEntries(ids).orEmpty()
    val isActive: Boolean get() = ids.isNotEmpty() && entries.isNotEmpty()

    fun isSelected(historyIds: List<Long>): Boolean = isActive && ids.containsAll(historyIds)

    fun toggle(historyIds: List<Long>) {
        ids = ids.toggled(historyIds)
    }

    fun selectAll() {
        ids = content?.allEntries().orEmpty().mapTo(mutableSetOf()) { it.historyId }
    }

    fun clear() {
        ids = emptySet()
    }
}

@Composable
fun rememberHistorySelection(content: HistoryContent?): HistorySelectionState {
    val selection = remember { HistorySelectionState() }
    selection.content = content
    return selection
}
