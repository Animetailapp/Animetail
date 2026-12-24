package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueSnapshot
import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.PlayerState
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastDevice
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastItem
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastQueue
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastState
import eu.kanade.tachiyomi.ui.player.cast.shownSpeed

/** What the receiver is doing, in the words the cast controls show. */
enum class CastPlaybackStatus {
    CONNECTING,
    NOTHING_LOADED,
    LOADING,
    BUFFERING,
    PLAYING,
    PAUSED,
    STOPPED,
    FINISHED,
    FAILED,
}

/** Everything the direct cast controls show, derived from the session, its queue and the clock. */
@Immutable
data class DirectCastUiState(
    val deviceName: String,
    val status: CastPlaybackStatus,
    val title: String,
    val subtitle: String,
    val imageUrl: String?,
    val positionSeconds: Double,
    val durationSeconds: Double,
    val volume: Float,
    val muted: Boolean,
    val playbackSpeed: Float,
    val upcoming: List<DirectCastItem>,
    val queue: CastQueueSnapshot,
    val hasPrevious: Boolean,
    val hasNext: Boolean,
    /** Real seconds left before the next queued video starts on its own, when it will. */
    val nextStartsInSeconds: Double?,
) {
    val isPlaying: Boolean get() = status == CastPlaybackStatus.PLAYING || status == CastPlaybackStatus.BUFFERING

    val canControlPlayback: Boolean
        get() = status in setOf(
            CastPlaybackStatus.PLAYING,
            CastPlaybackStatus.PAUSED,
            CastPlaybackStatus.BUFFERING,
        )

    /** Play also works on a stopped, finished or failed video: it loads it again. */
    val canPlay: Boolean
        get() = canControlPlayback ||
            (status in REPLAYABLE && (title.isNotEmpty() || imageUrl != null))

    val progress: Float
        get() = if (durationSeconds > 0) (positionSeconds / durationSeconds).toFloat().coerceIn(0f, 1f) else 0f

    companion object {
        private val REPLAYABLE = setOf(
            CastPlaybackStatus.STOPPED,
            CastPlaybackStatus.FINISHED,
            CastPlaybackStatus.FAILED,
        )

        /** How close to the end the controls announce the next queued video. */
        private const val NEXT_ANNOUNCE_SECONDS = 30.0

        fun from(
            state: DirectCastState?,
            queue: DirectCastQueue,
            device: DirectCastDevice?,
            playbackSpeed: Float,
            autoplay: Boolean,
            nowMs: Long,
            stoppedAtSeconds: Double? = null,
        ): DirectCastUiState {
            val media = state?.media
            val current = queue.current
            val stopped = stoppedAtSeconds != null && current != null
            val position = stoppedAtSeconds.takeIf { stopped } ?: state?.estimatedPositionSeconds(nowMs) ?: 0.0
            val status = if (stopped) CastPlaybackStatus.STOPPED else status(state)
            val duration = media?.durationSeconds ?: 0.0
            // Real seconds: at 2x, the last 30 s of video take 15.
            val remaining = (duration - position) / (media?.playbackRate?.takeIf { it > 0 } ?: 1.0)
            return DirectCastUiState(
                deviceName = device?.name.orEmpty(),
                status = status,
                title = media?.title ?: current?.title.orEmpty(),
                subtitle = media?.subtitle ?: current?.subtitle.orEmpty(),
                imageUrl = media?.imageUrl ?: current?.imageUrl,
                positionSeconds = position,
                durationSeconds = duration,
                volume = state?.volumeLevel?.toFloat() ?: 1f,
                muted = state?.muted == true,
                playbackSpeed = shownSpeed(media?.playbackRate?.toFloat(), playbackSpeed),
                upcoming = queue.upcoming,
                queue = queue.snapshot(),
                hasPrevious = queue.previous != null || position > 0,
                hasNext = queue.next != null,
                nextStartsInSeconds = remaining.takeIf {
                    autoplay && queue.next != null && status == CastPlaybackStatus.PLAYING &&
                        duration > 0 && it <= NEXT_ANNOUNCE_SECONDS
                },
            )
        }

        private fun status(state: DirectCastState?): CastPlaybackStatus {
            if (state == null || state.phase != DirectCastState.Phase.CONNECTED) return CastPlaybackStatus.CONNECTING
            val media = state.media ?: return CastPlaybackStatus.NOTHING_LOADED
            return when (media.playerState) {
                PlayerState.PLAYING -> CastPlaybackStatus.PLAYING

                PlayerState.PAUSED -> CastPlaybackStatus.PAUSED

                PlayerState.BUFFERING -> CastPlaybackStatus.BUFFERING

                PlayerState.LOADING -> CastPlaybackStatus.LOADING

                PlayerState.IDLE -> when (media.idleReason) {
                    "FINISHED" -> CastPlaybackStatus.FINISHED
                    "ERROR" -> CastPlaybackStatus.FAILED
                    else -> CastPlaybackStatus.NOTHING_LOADED
                }

                PlayerState.UNKNOWN -> CastPlaybackStatus.LOADING
            }
        }
    }
}
