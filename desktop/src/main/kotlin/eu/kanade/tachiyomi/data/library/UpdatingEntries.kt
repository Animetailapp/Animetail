package eu.kanade.tachiyomi.data.library

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Desktop counterpart of Android `UpdatingEntries.kt`: tracks currently updating entry IDs thread-safely.
 */
class UpdatingEntries {
    private val _ids = MutableStateFlow<Set<Long>>(emptySet())
    val ids: StateFlow<Set<Long>> = _ids.asStateFlow()

    fun add(entryId: Long) {
        _ids.update { it + entryId }
    }

    fun remove(entryId: Long) {
        _ids.update { it - entryId }
    }

    fun clear() {
        _ids.value = emptySet()
    }

    operator fun contains(entryId: Long): Boolean = entryId in _ids.value
}
