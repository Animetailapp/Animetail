package eu.kanade.tachiyomi.ui.player.cast

/**
 * Pure JVM session lifecycle listener interface matching Android's `CastSessionListener`.
 */
interface CastSessionListener {
    fun onSessionStarting(deviceName: String) {}
    fun onSessionStarted(deviceName: String) {}
    fun onSessionStartFailed(deviceName: String, error: String?) {}
    fun onSessionEnded(deviceName: String) {}
    fun onSessionResumed(deviceName: String) {}
}
