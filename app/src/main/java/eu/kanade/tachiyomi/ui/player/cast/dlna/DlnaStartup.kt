package eu.kanade.tachiyomi.ui.player.cast.dlna

import android.os.SystemClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The wait between giving a renderer a video and being able to play and seek it: right after
 * SetAVTransportURI it is TRANSITIONING and answers Play with "Transport is locked" (705).
 */
internal object DlnaStartup {
    private val OPENING_STATES = setOf("TRANSITIONING", "NO_MEDIA_PRESENT")

    private const val POLL_MS = 300L
    private const val OPEN_TIMEOUT_MS = 15_000L
    private const val PLAYING_TIMEOUT_MS = 5_000L
    private const val BUFFERING_TIMEOUT_MS = 45_000L
    private const val PLAY_ATTEMPTS = 5
    private const val PLAY_RETRY_MS = 500L

    /** Waits until the renderer has opened the video; gives up quietly after [OPEN_TIMEOUT_MS]. */
    suspend fun awaitOpened(renderer: DlnaRenderer) {
        withTimeoutOrNull(OPEN_TIMEOUT_MS) {
            while (DlnaClient.transportState(renderer) in OPENING_STATES) delay(POLL_MS)
        }
    }

    /**
     * Waits until the renderer reports PLAYING, which it needs before it accepts a seek. An HLS
     * stream keeps it TRANSITIONING while it buffers the first segments, over 10 s on a Samsung
     * M80H, so only the time spent in other states counts against [PLAYING_TIMEOUT_MS].
     */
    suspend fun awaitPlaying(renderer: DlnaRenderer): Boolean =
        withTimeoutOrNull(BUFFERING_TIMEOUT_MS) { pollUntilPlaying(renderer) } ?: false

    private suspend fun pollUntilPlaying(renderer: DlnaRenderer): Boolean {
        var waitingSince = SystemClock.elapsedRealtime()
        while (SystemClock.elapsedRealtime() - waitingSince <= PLAYING_TIMEOUT_MS) {
            when (DlnaClient.transportState(renderer)) {
                "PLAYING" -> return true
                "TRANSITIONING" -> waitingSince = SystemClock.elapsedRealtime()
            }
            delay(POLL_MS)
        }
        return false
    }

    /** Plays, trying again while the renderer says its transport is still locked. */
    suspend fun play(renderer: DlnaRenderer) {
        repeat(PLAY_ATTEMPTS - 1) {
            try {
                DlnaClient.play(renderer)
                return
            } catch (e: DlnaSoapException) {
                if (!e.isTransportLocked) throw e
            }
            delay(PLAY_RETRY_MS)
        }
        DlnaClient.play(renderer)
    }
}
