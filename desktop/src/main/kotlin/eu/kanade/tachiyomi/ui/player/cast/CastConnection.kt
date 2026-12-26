package eu.kanade.tachiyomi.ui.player.cast

import com.animetail.desktop.player.CastPlaybackStatus
import com.animetail.desktop.player.CastSessionManager

/**
 * Pure JVM cast connection facade matching Android's `CastConnection`.
 */
object CastConnection {
    val isConnected: Boolean
        get() = CastSessionManager.state.value.status != CastPlaybackStatus.DISCONNECTED

    val activeDeviceName: String?
        get() = CastSessionManager.state.value.connectedDevice?.name

    fun disconnect() {
        CastSessionManager.disconnect()
    }
}
