package eu.kanade.tachiyomi.ui.player.cast

import com.google.android.gms.cast.MediaStatus
import eu.kanade.tachiyomi.ui.player.CastManager.CastState
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastPlaybackStatus

/** The receiver's player state and idle reason, as the Cast SDK reports them. */
data class RemotePlayerStatus(val playerState: Int, val idleReason: Int)

/**
 * Maps a Google Cast session onto the status the Direct Cast controls already show.
 *
 * @param sending the phone is still resolving or sending the video, which the receiver can't know yet.
 */
fun googleCastPlaybackStatus(
    castState: CastState,
    sending: Boolean,
    remote: RemotePlayerStatus?,
): CastPlaybackStatus = when {
    castState == CastState.CONNECTING -> CastPlaybackStatus.CONNECTING

    castState == CastState.DISCONNECTED -> CastPlaybackStatus.NOTHING_LOADED

    sending -> CastPlaybackStatus.LOADING

    remote == null -> CastPlaybackStatus.NOTHING_LOADED

    else -> when (remote.playerState) {
        MediaStatus.PLAYER_STATE_PLAYING -> CastPlaybackStatus.PLAYING

        MediaStatus.PLAYER_STATE_PAUSED -> CastPlaybackStatus.PAUSED

        MediaStatus.PLAYER_STATE_BUFFERING -> CastPlaybackStatus.BUFFERING

        MediaStatus.PLAYER_STATE_LOADING -> CastPlaybackStatus.LOADING

        MediaStatus.PLAYER_STATE_IDLE -> when (remote.idleReason) {
            MediaStatus.IDLE_REASON_FINISHED -> CastPlaybackStatus.FINISHED
            MediaStatus.IDLE_REASON_ERROR -> CastPlaybackStatus.FAILED
            else -> CastPlaybackStatus.NOTHING_LOADED
        }

        else -> CastPlaybackStatus.NOTHING_LOADED
    }
}
