package eu.kanade.tachiyomi.ui.player.cast

import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.min

/**
 * Sends [speed] to a video that just started playing, and once more if the receiver still plays it at 1x.
 * Receivers report the speed a video was loaded with, or the one of the previous episode, without
 * applying it, so only the progress of the video tells.
 *
 * @param position asks the receiver for its position in seconds, null while it isn't playing.
 */
internal suspend fun ensureSpeed(
    speed: Double,
    nowMs: () -> Long,
    position: suspend () -> Double?,
    setSpeed: suspend (Double) -> Unit,
) {
    changeSpeed(speed, setSpeed)
    if (ignoresSpeed(speed, nowMs, position)) changeSpeed(speed, setSpeed)
}

// A receiver that takes the speed for already set ignores it, so it gets one too close to be noticed first
private suspend fun changeSpeed(speed: Double, setSpeed: suspend (Double) -> Unit) {
    if (speed != 1.0) setSpeed(if (speed > 1.0) speed - SPEED_NUDGE else speed + SPEED_NUDGE)
    setSpeed(speed)
}

private suspend fun ignoresSpeed(speed: Double, nowMs: () -> Long, position: suspend () -> Double?): Boolean {
    if (speed == 1.0) return false
    var previousSeconds: Double? = null
    var previousMs = 0L
    repeat(MAX_CHECKS) {
        val seconds = position()
        val ms = nowMs()
        val from = previousSeconds
        if (seconds != null && from != null) {
            followsSpeed(speed, seconds - from, (ms - previousMs) / 1000.0)?.let { return !it }
        }
        previousSeconds = seconds
        previousMs = ms
        delay(CHECK_INTERVAL_MS)
    }
    return false
}

/** Whether the progress matches [speed] rather than 1x, or null after a seek or while buffering. */
internal fun followsSpeed(speed: Double, videoSeconds: Double, realSeconds: Double): Boolean? {
    val measured = videoSeconds / realSeconds
    val fromSpeed = abs(measured - speed)
    val fromNormal = abs(measured - 1.0)
    return if (min(fromSpeed, fromNormal) > MAX_DEVIATION) null else fromSpeed <= fromNormal
}

/** The speed to show: [chosen] unless the receiver was really set to another one. */
internal fun shownSpeed(reported: Float?, chosen: Float): Float =
    reported?.takeIf { it > 0 && abs(it - chosen) > SPEED_NUDGE * 1.5 } ?: chosen

private const val SPEED_NUDGE = 0.01
private const val CHECK_INTERVAL_MS = 1_000L
private const val MAX_CHECKS = 20
private const val MAX_DEVIATION = 0.2
