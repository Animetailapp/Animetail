package eu.kanade.tachiyomi.ui.player.cast.dlna

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay

/**
 * Where the video should be at [nowMs], advancing the last reported position by the time since
 * it was read; the renderer is only asked every second or so.
 */
internal fun interpolatedPosition(
    reportedSeconds: Double,
    reportedAtMs: Long,
    nowMs: Long,
    playing: Boolean,
    durationSeconds: Double,
): Double {
    if (!playing) return reportedSeconds
    val elapsedSeconds = (nowMs - reportedAtMs).coerceAtLeast(0) / MILLIS_PER_SECOND
    val position = reportedSeconds + elapsedSeconds
    return if (durationSeconds > 0) position.coerceAtMost(durationSeconds) else position
}

/** The position of the video on the TV, moving smoothly between the renderer's answers. */
@Composable
internal fun rememberLivePosition(state: DlnaPlayback.State): State<Double> =
    produceState(
        initialValue = state.positionSeconds,
        state.positionSeconds,
        state.positionReadAtMs,
        state.isPlaying,
        state.durationSeconds,
    ) {
        while (true) {
            value = interpolatedPosition(
                state.positionSeconds,
                state.positionReadAtMs,
                SystemClock.elapsedRealtime(),
                state.isPlaying,
                state.durationSeconds,
            )
            if (!state.isPlaying) break
            delay(TICK_MS)
        }
    }

private const val TICK_MS = 250L
private const val MILLIS_PER_SECOND = 1000.0
