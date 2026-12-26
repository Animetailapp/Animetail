package eu.kanade.tachiyomi.ui.player.cast.dlna

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay

/**
 * Where the video should be at [nowMs], advancing the last reported position by the time since
 * it was read from the renderer.
 */
fun interpolatedPosition(
    reportedSeconds: Double,
    reportedAtMs: Long,
    nowMs: Long,
    playing: Boolean,
    durationSeconds: Double,
): Double {
    if (!playing) return reportedSeconds
    val elapsedSeconds = (nowMs - reportedAtMs).coerceAtLeast(0L) / MILLIS_PER_SECOND
    val position = reportedSeconds + elapsedSeconds
    return if (durationSeconds > 0.0) position.coerceAtMost(durationSeconds) else position
}

/** Smooth position state updated between renderer polls. */
@Composable
fun rememberLivePosition(
    positionSeconds: Double,
    positionReadAtMs: Long,
    isPlaying: Boolean,
    durationSeconds: Double,
): State<Double> = produceState(
    initialValue = positionSeconds,
    positionSeconds,
    positionReadAtMs,
    isPlaying,
    durationSeconds,
) {
    while (true) {
        value = interpolatedPosition(
            reportedSeconds = positionSeconds,
            reportedAtMs = positionReadAtMs,
            nowMs = System.currentTimeMillis(),
            playing = isPlaying,
            durationSeconds = durationSeconds,
        )
        if (!isPlaying) break
        delay(TICK_MS)
    }
}

private const val TICK_MS = 250L
private const val MILLIS_PER_SECOND = 1000.0
