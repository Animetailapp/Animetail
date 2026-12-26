package eu.kanade.tachiyomi.ui.player.cast

import kotlin.math.abs

/**
 * 1:1 desktop port of Android's `CastPlaybackSpeed` speed state machine.
 */
class CastPlaybackSpeed(
    private val rememberSpeed: () -> Boolean,
    private val onSendSpeed: (Double) -> Unit,
) {
    private var playingEpisode: Any? = null
    private var pendingOnReceiver = false

    @Volatile
    var current: Float = 1f
        private set

    fun choose(speed: Float) {
        current = speed.coerceIn(MIN_SPEED, MAX_SPEED)
        onSendSpeed(current.toDouble())
    }

    /** Resets to 1x unless the user opted to keep cast speed across episodes. */
    fun startOver() {
        if (!rememberSpeed()) current = 1f
    }

    /** Speed to load [nextEpisodeId] at when replacing [currentEpisodeId]. */
    fun forLoad(currentEpisodeId: Any?, nextEpisodeId: Any?): Double {
        if (currentEpisodeId != nextEpisodeId) startOver()
        return current.toDouble()
    }

    /** Starts each new episode over and re-applies speed when the receiver started at another rate. */
    fun onStatusUpdated(episodeId: Any?, isIdle: Boolean, isPlaying: Boolean, receiverRate: Double) {
        if (isIdle) return
        if (episodeId != playingEpisode) {
            playingEpisode = episodeId
            pendingOnReceiver = true
            startOver()
        }
        if (!pendingOnReceiver || !isPlaying) return
        pendingOnReceiver = false
        val target = current.toDouble()
        if (abs(receiverRate - target) > 0.01) {
            onSendSpeed(target)
        }
    }

    companion object {
        const val MIN_SPEED = 0.5f
        const val MAX_SPEED = 2.0f
        val SPEEDS = listOf(0.5f, 0.75f, 0.9f, 1f, 1.1f, 1.25f, 1.5f, 1.75f, 2f)
    }
}
