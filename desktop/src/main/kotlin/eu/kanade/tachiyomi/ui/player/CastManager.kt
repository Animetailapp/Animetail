package eu.kanade.tachiyomi.ui.player

import com.animetail.desktop.player.CastPlaybackStatus
import com.animetail.desktop.player.CastSessionManager
import com.animetail.desktop.player.CastSessionState
import kotlinx.coroutines.flow.StateFlow

/**
 * Pure JVM cast manager facade matching Android's `CastManager`, delegating to [CastSessionManager].
 */
class CastManager {
    enum class CastState {
        DISCONNECTED,
        CONNECTING,
        CONNECTED,
    }

    val sessionState: StateFlow<CastSessionState> = CastSessionManager.state

    val castState: CastState
        get() = when (CastSessionManager.state.value.status) {
            CastPlaybackStatus.DISCONNECTED -> CastState.DISCONNECTED
            CastPlaybackStatus.CONNECTING -> CastState.CONNECTING
            else -> CastState.CONNECTED
        }

    fun togglePlayPause() = CastSessionManager.togglePlayPause()
    fun next() = CastSessionManager.next()
    fun previous() = CastSessionManager.previous()
    fun stopPlayback() = CastSessionManager.stopPlayback()
    fun disconnect() = CastSessionManager.disconnect()
}
