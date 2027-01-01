package eu.kanade.tachiyomi.ui.player.cast

import com.animetail.desktop.player.CastPlaybackStatus

/**
 * Pure JVM receiver status descriptor matching Android's `RemotePlayerStatus`.
 */
data class RemotePlayerStatus(val playerState: String, val idleReason: String = "")

/**
 * Maps a Cast session onto [CastPlaybackStatus] matching Android's `googleCastPlaybackStatus`.
 */
fun googleCastPlaybackStatus(
    connected: Boolean,
    connecting: Boolean,
    sending: Boolean,
    remote: RemotePlayerStatus?,
): CastPlaybackStatus = when {
    connecting -> CastPlaybackStatus.CONNECTING

    !connected -> CastPlaybackStatus.NOTHING_LOADED

    sending -> CastPlaybackStatus.LOADING

    remote == null -> CastPlaybackStatus.NOTHING_LOADED

    else -> when (remote.playerState.uppercase()) {
        "PLAYING" -> CastPlaybackStatus.PLAYING

        "PAUSED" -> CastPlaybackStatus.PAUSED

        "BUFFERING" -> CastPlaybackStatus.BUFFERING

        "LOADING" -> CastPlaybackStatus.LOADING

        "IDLE" -> when (remote.idleReason.uppercase()) {
            "FINISHED" -> CastPlaybackStatus.FINISHED
            "ERROR" -> CastPlaybackStatus.FAILED
            else -> CastPlaybackStatus.NOTHING_LOADED
        }

        else -> CastPlaybackStatus.NOTHING_LOADED
    }
}
