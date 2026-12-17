package eu.kanade.tachiyomi.ui.player.cast.dlna

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DlnaLivePositionTest {

    @Test
    fun `advances by the elapsed time`() {
        assertEquals(
            12.0,
            interpolatedPosition(10.0, 1_000, 3_000, playing = true, durationSeconds = 100.0),
        )
    }

    @Test
    fun `stays put while not playing`() {
        assertEquals(
            10.0,
            interpolatedPosition(10.0, 1_000, 3_000, playing = false, durationSeconds = 100.0),
        )
    }

    @Test
    fun `never passes the duration`() {
        assertEquals(100.0, interpolatedPosition(99.0, 0, 5_000, playing = true, durationSeconds = 100.0))
    }
}
