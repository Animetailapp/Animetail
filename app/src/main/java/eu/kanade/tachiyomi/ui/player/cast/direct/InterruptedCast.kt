package eu.kanade.tachiyomi.ui.player.cast.direct

/**
 * A session that ended without the user asking for it: the TV was turned off, closed its media app
 * after a long pause, or the network went away. The queue stays, so reconnecting continues from here.
 */
data class InterruptedCast(
    val device: DirectCastDevice,
    val positionSeconds: Double,
    val durationSeconds: Double?,
)
