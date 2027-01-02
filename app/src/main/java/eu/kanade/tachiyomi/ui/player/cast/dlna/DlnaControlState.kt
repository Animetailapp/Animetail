package eu.kanade.tachiyomi.ui.player.cast.dlna

import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastPlaybackStatus
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastTransportState

/** AVTransport's transport state in the status pill shared with direct cast. */
internal val DlnaPlayback.State.playbackStatus
    get() = when {
        lostRenderer != null -> if (busy) CastPlaybackStatus.CONNECTING else CastPlaybackStatus.DISCONNECTED
        busy -> CastPlaybackStatus.LOADING
        media == null -> CastPlaybackStatus.NOTHING_LOADED
        transportState == "PLAYING" -> CastPlaybackStatus.PLAYING
        transportState == "PAUSED_PLAYBACK" -> CastPlaybackStatus.PAUSED
        transportState == "TRANSITIONING" -> CastPlaybackStatus.BUFFERING
        transportState == "STOPPED" -> CastPlaybackStatus.STOPPED
        transportState == "NO_MEDIA_PRESENT" -> CastPlaybackStatus.NOTHING_LOADED
        else -> CastPlaybackStatus.LOADING
    }

/** Whether the buttons can act: the renderer is chosen and no command is in flight. */
internal val DlnaPlayback.State.controllable get() = renderer != null && !busy

/** Whether the renderer is gone and nothing is connecting to one. */
internal val DlnaPlayback.State.waitsForRenderer get() = lostRenderer != null && !busy

/** Disconnecting also cancels a video being sent, so it stays possible while loading. */
internal val DlnaPlayback.State.canDisconnect get() = renderer != null || connecting != null

internal fun DlnaPlayback.State.transportState() = CastTransportState(
    canControl = controllable,
    canPlay = (controllable && media != null) || waitsForRenderer,
    isPlaying = isPlaying,
    loading = busy,
    hasPrevious = queue.hasPrevious || positionSeconds > 0,
    hasNext = queue.next != null,
)

/**
 * Seconds before the queued episode starts on its own, once the end is near and the setting
 * lets the queue advance; null otherwise.
 */
internal fun DlnaPlayback.State.nextStartsInSeconds(autoplayNext: Boolean): Double? {
    if (!autoplayNext || queue.next == null || !isPlaying || durationSeconds <= 0) return null
    val remaining = durationSeconds - positionSeconds
    return remaining.takeIf { it <= ANNOUNCE_SECONDS }
}

private const val ANNOUNCE_SECONDS = 30.0
