package eu.kanade.tachiyomi.ui.download.library

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pure JVM controller managing item selection and deletion within a single downloaded title.
 */
class DownloadedTitleController(
    private val batchActions: DownloadBatchActions,
) {
    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    fun toggle(id: Long) {
        _selectedIds.value = batchActions.toggleSelection(_selectedIds.value, id)
    }

    fun selectAll(ids: List<Long>) {
        _selectedIds.value = batchActions.selectAll(ids)
    }

    fun clear() {
        _selectedIds.value = batchActions.clearSelection()
    }

    fun deleteSelected() {
        _selectedIds.value = batchActions.deleteSelected(_selectedIds.value)
    }
}
