package eu.kanade.tachiyomi.ui.player.cast.dlna

import com.animetail.desktop.player.CastPlaybackStatus

/**
 * Pure JVM DLNA AVTransport state mapping matching Android's `DlnaControlState`.
 */
object DlnaControlState {
    const val ANNOUNCE_SECONDS = 30.0

    fun playbackStatus(
        busy: Boolean,
        hasMedia: Boolean,
        transportState: String,
    ): CastPlaybackStatus = when {
        busy -> CastPlaybackStatus.LOADING
        !hasMedia -> CastPlaybackStatus.NOTHING_LOADED
        transportState == "PLAYING" -> CastPlaybackStatus.PLAYING
        transportState == "PAUSED_PLAYBACK" -> CastPlaybackStatus.PAUSED
        transportState == "TRANSITIONING" -> CastPlaybackStatus.BUFFERING
        transportState == "STOPPED" -> CastPlaybackStatus.NOTHING_LOADED
        transportState == "NO_MEDIA_PRESENT" -> CastPlaybackStatus.NOTHING_LOADED
        else -> CastPlaybackStatus.LOADING
    }

    fun nextStartsInSeconds(
        autoplayNext: Boolean,
        hasNext: Boolean,
        isPlaying: Boolean,
        positionSeconds: Double,
        durationSeconds: Double,
    ): Double? {
        if (!autoplayNext || !hasNext || !isPlaying || durationSeconds <= 0.0) return null
        val remaining = durationSeconds - positionSeconds
        return remaining.takeIf { it <= ANNOUNCE_SECONDS }
    }
}
