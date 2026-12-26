package eu.kanade.tachiyomi.ui.player.cast

import com.animetail.desktop.player.CastSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pure JVM lifecycle facade matching Android's `CastProxyService`.
 */
object CastProxyService {
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    fun start() {
        _isRunning.value = true
    }

    fun stop() {
        CastSessionManager.stopRelayOnly()
        _isRunning.value = false
    }
}
