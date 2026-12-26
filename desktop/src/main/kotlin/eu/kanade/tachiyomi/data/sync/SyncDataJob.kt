package eu.kanade.tachiyomi.data.sync

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SyncDataJob {
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    suspend fun run(syncManager: SyncManager): Result<String> {
        if (_isRunning.value) return Result.success("Sync already running.")
        _isRunning.value = true
        return try {
            syncManager.syncActiveService()
        } finally {
            _isRunning.value = false
        }
    }
}
