package eu.kanade.tachiyomi.data.watchparty.sync

import eu.kanade.tachiyomi.data.watchparty.room.PlaybackState
import kotlin.math.abs

/** What the player has to do to be where the room is. */
sealed interface SyncAction {
    data object None : SyncAction

    /** Plays a bit faster or slower until it catches up, which is barely noticed. */
    data class ChangeSpeed(val speed: Float) : SyncAction

    data class Seek(val positionMillis: Long) : SyncAction
}

/** Decides how to correct the difference between the player and the room. */
class PlaybackSync {
    private var isAdjusting = false
    private var lastSeekAtMillis: Long? = null

    /**
     * @param hostMillis the time of the host's clock, see [HostClock].
     * @param isLoading the player is waiting for the video, so seeking again would only make it wait longer.
     */
    fun correct(room: PlaybackState, positionMillis: Long, hostMillis: Long, isLoading: Boolean): SyncAction {
        if (isLoading) return SyncAction.None
        val target = room.positionAt(hostMillis)
        val behind = target - positionMillis
        val needsSeek = abs(behind) > if (room.isPlaying) MAX_SPEED_CORRECTION_MILLIS else PAUSED_TOLERANCE_MILLIS
        if (needsSeek) return seek(target, hostMillis)

        val tolerance = if (isAdjusting) SETTLED_MILLIS else TOLERANCE_MILLIS
        isAdjusting = room.isPlaying && abs(behind) > tolerance
        return when {
            !room.isPlaying -> SyncAction.None
            !isAdjusting -> SyncAction.ChangeSpeed(room.speed)
            behind > 0 -> SyncAction.ChangeSpeed(room.speed * (1 + SPEED_CORRECTION))
            else -> SyncAction.ChangeSpeed(room.speed * (1 - SPEED_CORRECTION))
        }
    }

    private fun seek(target: Long, hostMillis: Long): SyncAction {
        val sinceLastSeek = lastSeekAtMillis?.let { hostMillis - it }
        if (sinceLastSeek != null && sinceLastSeek in 0 until MIN_MILLIS_BETWEEN_SEEKS) return SyncAction.None
        lastSeekAtMillis = hostMillis
        isAdjusting = false
        return SyncAction.Seek(target)
    }

    /** The host moved the video, so the next correction can seek right away. */
    fun onRoomPlaybackChanged() {
        lastSeekAtMillis = null
    }

    private companion object {
        const val TOLERANCE_MILLIS = 300L
        const val SETTLED_MILLIS = 80L
        const val PAUSED_TOLERANCE_MILLIS = 500L
        const val MAX_SPEED_CORRECTION_MILLIS = 3_000L
        const val MIN_MILLIS_BETWEEN_SEEKS = 8_000L
        const val SPEED_CORRECTION = 0.05f
    }
}

/** Estimates the clock of the host from the answers to pings, trusting the fastest ones the most. */
class HostClock {
    private val samples = ArrayDeque<Sample>()

    val offsetMillis: Long? get() = samples.minByOrNull(Sample::roundTripMillis)?.offsetMillis

    fun onPong(sentAtMillis: Long, hostMillis: Long, receivedAtMillis: Long) {
        val roundTrip = receivedAtMillis - sentAtMillis
        if (roundTrip < 0) return
        samples += Sample(roundTrip, hostMillis + roundTrip / 2 - receivedAtMillis)
        if (samples.size > MAX_SAMPLES) samples.removeFirst()
    }

    private class Sample(val roundTripMillis: Long, val offsetMillis: Long)

    private companion object {
        const val MAX_SAMPLES = 8
    }
}
