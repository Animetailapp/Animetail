package eu.kanade.tachiyomi.ui.player.utils

/**
 * 1:1 desktop port of Android's `PlaybackStallDetector`.
 * Detects a stream that never starts playing (no progress for [timeoutSeconds] of unpaused time)
 * so the player can fall back to the next server even when mpv does not emit an error.
 */
class PlaybackStallDetector(private val timeoutSeconds: Int) {

    private var active = false
    private var stalledSeconds = 0
    private var loadingSeconds = 0
    private var restartPosition: Float? = null
    private var suspended = false

    val isActive: Boolean
        @Synchronized get() = active

    @Synchronized
    fun start() {
        active = true
        stalledSeconds = 0
        loadingSeconds = 0
        restartPosition = null
    }

    @Synchronized
    fun stop() {
        active = false
    }

    @Synchronized
    fun suspend() {
        suspended = true
    }

    @Synchronized
    fun resume() {
        suspended = false
        stalledSeconds = 0
    }

    @Synchronized
    fun onPlaybackRestart(position: Float) {
        if (active) restartPosition = position
    }

    @Synchronized
    fun onLoadingProgress() {
        if (active && restartPosition == null && loadingSeconds < timeoutSeconds * MAX_LOADING_TIMEOUTS) {
            stalledSeconds = 0
        }
    }

    @Synchronized
    fun onPosition(position: Float) {
        val from = restartPosition ?: return
        if (position >= from + PROGRESS_SECONDS) active = false
    }

    @Synchronized
    fun tick(pausedByUser: Boolean): Boolean {
        if (!active || suspended || pausedByUser) return false
        if (restartPosition == null) loadingSeconds++
        stalledSeconds++
        if (stalledSeconds < timeoutSeconds) return false
        active = false
        return true
    }

    private companion object {
        const val PROGRESS_SECONDS = 1f
        const val MAX_LOADING_TIMEOUTS = 4
    }
}
