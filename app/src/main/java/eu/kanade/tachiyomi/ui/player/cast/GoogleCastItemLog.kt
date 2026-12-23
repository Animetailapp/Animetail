package eu.kanade.tachiyomi.ui.player.cast

import android.os.SystemClock
import com.google.android.gms.cast.MediaError
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import logcat.LogPriority
import logcat.logcat

internal const val GOOGLE_CAST_LOG_TAG = "GoogleCast"

/**
 * Logs where each video was when the receiver left it, because a queue moves on without saying why.
 * Only ids are written: the log can be shared, and titles may belong to secret categories.
 */
internal class GoogleCastItemLog(private val client: RemoteMediaClient) : RemoteMediaClient.Callback() {

    private var itemId: Int? = null
    private var positionMs = 0L
    private var durationMs = 0L
    private var readAtMs = 0L
    private var wasIdle = false

    override fun onStatusUpdated() {
        val status = client.mediaStatus ?: return
        val isIdle = status.playerState == MediaStatus.PLAYER_STATE_IDLE
        val leftItem = itemId?.takeIf { it != status.currentItemId || (isIdle && !wasIdle) }
        if (leftItem != null) {
            logcat(GOOGLE_CAST_LOG_TAG, LogPriority.INFO) {
                "Item $leftItem left, last seen at $positionMs of $durationMs ms " +
                    "${SystemClock.elapsedRealtime() - readAtMs} ms ago. Now item ${status.currentItemId}, " +
                    "loading ${status.loadingItemId}, state ${status.playerState}, idle reason ${status.idleReason}"
            }
        }
        itemId = status.currentItemId
        wasIdle = isIdle
        if (isIdle) return
        positionMs = client.approximateStreamPosition
        durationMs = client.streamDuration
        readAtMs = SystemClock.elapsedRealtime()
    }

    // A queue also moves on when a video fails, which looks the same as playing it to the end.
    override fun onMediaError(error: MediaError) {
        logcat(GOOGLE_CAST_LOG_TAG, LogPriority.WARN) {
            "Error in item $itemId: ${error.type}, code ${error.detailedErrorCode}, reason ${error.reason}"
        }
    }
}
