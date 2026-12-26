package eu.kanade.tachiyomi.data.sync

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface SyncNotificationState {
    data object Idle : SyncNotificationState
    data class Running(val serviceName: String) : SyncNotificationState
    data class Completed(val message: String) : SyncNotificationState
    data class Failed(val errorMessage: String) : SyncNotificationState
}

class SyncNotifier {
    private val _state = MutableStateFlow<SyncNotificationState>(SyncNotificationState.Idle)
    val state: StateFlow<SyncNotificationState> = _state.asStateFlow()

    fun showStarted(serviceName: String) {
        _state.value = SyncNotificationState.Running(serviceName)
    }

    fun showSuccess(message: String) {
        _state.value = SyncNotificationState.Completed(message)
    }

    fun showError(errorMessage: String) {
        _state.value = SyncNotificationState.Failed(errorMessage)
    }

    fun clear() {
        _state.value = SyncNotificationState.Idle
    }
}
