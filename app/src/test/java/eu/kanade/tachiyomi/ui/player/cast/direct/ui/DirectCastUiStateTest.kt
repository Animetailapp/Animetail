package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.MediaStatus
import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.PlayerState
import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.RunningApp
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastDevice
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastItem
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastQueue
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastState
import eu.kanade.tachiyomi.ui.player.cast.direct.InterruptedCast
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DirectCastUiStateTest {

    private val connected = DirectCastState().onAppJoined(RunningApp("CC1AD845", "s", "t", null))
    private val queue = DirectCastQueue()
        .playNow(DirectCastItem(1, "{}", "Anime", "Episode 1", null, 1))
        .enqueue(DirectCastItem(2, "{}", "Anime", "Episode 2", null, 2))

    private fun playing(position: Double, state: PlayerState = PlayerState.PLAYING, idleReason: String? = null) =
        connected.onMediaStatus(
            listOf(
                MediaStatus(1, state, position, 600.0, idleReason, emptyList(), "Anime", "Episode 1", null, null, 1.5),
            ),
            nowMs = 0,
        )

    private fun ui(state: DirectCastState?, autoplay: Boolean = true, nowMs: Long = 0) =
        DirectCastUiState.from(state, queue, null, playbackSpeed = 1f, autoplay = autoplay, nowMs = nowMs)

    @Test
    fun `a stopped video shows where it stopped and can play again`() {
        val stopped = DirectCastUiState.from(
            playing(0.0, PlayerState.IDLE, idleReason = "CANCELLED"),
            queue,
            null,
            playbackSpeed = 1f,
            autoplay = true,
            nowMs = 0,
            stoppedAtSeconds = 321.0,
        )

        assertEquals(CastPlaybackStatus.STOPPED, stopped.status)
        assertEquals(321.0, stopped.positionSeconds, 0.001)
        assertTrue(stopped.canPlay)
    }

    @Test
    fun `a lost device keeps the video where it was and Play reconnects`() {
        val tv = DirectCastDevice("tv", "TV", "192.168.1.2")
        val interrupted = InterruptedCast(tv, positionSeconds = 321.0, durationSeconds = 600.0)
        fun lost(state: DirectCastState?, device: DirectCastDevice?) =
            DirectCastUiState.from(state, queue, device, 1f, autoplay = true, nowMs = 0, interrupted = interrupted)

        val disconnected = lost(state = null, device = null)
        assertEquals(CastPlaybackStatus.DISCONNECTED, disconnected.status)
        assertEquals("TV", disconnected.deviceName)
        assertEquals("Episode 1", disconnected.subtitle)
        assertEquals(321.0, disconnected.positionSeconds, 0.001)
        assertEquals(600.0, disconnected.durationSeconds, 0.001)
        assertEquals(listOf(2), disconnected.upcoming.map { it.id })
        assertTrue(disconnected.canPlay)
        assertFalse(disconnected.canControlPlayback)

        assertEquals(CastPlaybackStatus.CONNECTING, lost(state = null, device = tv).status)
        assertEquals(CastPlaybackStatus.LOADING, lost(connected, tv).status)
    }

    @Test
    fun `the position advances at the receiver's speed`() {
        assertEquals(103.0, ui(playing(100.0), nowMs = 2_000).positionSeconds, 0.001)
    }

    @Test
    fun `the next episode is announced near the end only when it starts on its own`() {
        assertEquals(20.0 / 1.5, ui(playing(580.0)).nextStartsInSeconds!!, 0.001)
        assertNull(ui(playing(500.0)).nextStartsInSeconds)
        assertNull(ui(playing(580.0), autoplay = false).nextStartsInSeconds)
        assertNull(ui(playing(580.0, PlayerState.PAUSED)).nextStartsInSeconds)
    }

    @Test
    fun `idle reasons tell finished from failed`() {
        assertEquals(CastPlaybackStatus.FINISHED, ui(playing(600.0, PlayerState.IDLE, "FINISHED")).status)
        assertEquals(CastPlaybackStatus.FAILED, ui(playing(0.0, PlayerState.IDLE, "ERROR")).status)
        assertEquals(CastPlaybackStatus.NOTHING_LOADED, ui(connected).status)
        assertEquals(CastPlaybackStatus.CONNECTING, ui(null).status)
    }

    @Test
    fun `speed comes from the receiver while media plays`() {
        assertEquals(1.5f, ui(playing(0.0)).playbackSpeed)
        assertEquals(1f, ui(connected).playbackSpeed)
    }
}
