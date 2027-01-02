package eu.kanade.tachiyomi.ui.player.cast

import com.google.android.gms.cast.MediaSeekOptions
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import logcat.LogPriority
import logcat.logcat
import java.util.concurrent.TimeUnit

private const val END_GAP_MS = 5_000L
private const val STATUS_TIMEOUT_SECONDS = 1L

/**
 * Where a jump of [offsetMs] from [positionMs] lands. A receiver told to seek to the end takes the
 * video as finished and starts the next one, so jumping forward stops shortly before it.
 *
 * @param durationMs 0 when it isn't known.
 */
internal fun relativeSeekTarget(positionMs: Long, offsetMs: Long, durationMs: Long): Long {
    val target = (positionMs + offsetMs).coerceAtLeast(0L)
    if (offsetMs <= 0 || durationMs <= 0) return target
    return target.coerceAtMost((durationMs - END_GAP_MS).coerceAtLeast(positionMs))
}

/**
 * Jumps [offsetMs] from where the receiver is. Between its messages the phone only estimates the
 * position, so it's asked first; if it doesn't answer, the estimate is used.
 */
internal fun RemoteMediaClient.seekBy(offsetMs: Long) {
    val itemId = mediaStatus?.currentItemId
    requestStatus().setResultCallback(
        { result ->
            if (mediaStatus?.currentItemId == itemId) {
                val positionMs = approximateStreamPosition
                val targetMs = relativeSeekTarget(positionMs, offsetMs, streamDuration)
                logcat(GOOGLE_CAST_LOG_TAG, LogPriority.INFO) {
                    "Seek of $offsetMs ms in item $itemId: $positionMs -> $targetMs of $streamDuration ms " +
                        "(position confirmed: ${result.status.isSuccess})"
                }
                seek(MediaSeekOptions.Builder().setPosition(targetMs).build())
            }
        },
        STATUS_TIMEOUT_SECONDS,
        TimeUnit.SECONDS,
    )
}
