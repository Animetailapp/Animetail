package eu.kanade.tachiyomi.ui.player.cast

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CastSpeedCheckTest {

    @Test
    fun `progress tells the real speed`() {
        assertEquals(true, followsSpeed(speed = 2.0, videoSeconds = 3.9, realSeconds = 2.0))
        assertEquals(false, followsSpeed(speed = 2.0, videoSeconds = 2.05, realSeconds = 2.0))
        assertEquals(false, followsSpeed(speed = 0.5, videoSeconds = 1.95, realSeconds = 2.0))
        assertEquals(true, followsSpeed(speed = 1.25, videoSeconds = 2.48, realSeconds = 2.0))
    }

    @Test
    fun `the automatic correction isn't shown`() {
        assertEquals(2f, shownSpeed(reported = 1.99f, chosen = 2f))
        assertEquals(1.5f, shownSpeed(reported = 1.5f, chosen = 2f))
        assertEquals(2f, shownSpeed(reported = null, chosen = 2f))
    }

    @Test
    fun `seeks and buffering tell nothing`() {
        assertNull(followsSpeed(speed = 2.0, videoSeconds = 38.0, realSeconds = 2.0))
        assertNull(followsSpeed(speed = 2.0, videoSeconds = -90.0, realSeconds = 2.0))
        assertNull(followsSpeed(speed = 2.0, videoSeconds = 0.3, realSeconds = 2.0))
    }

    @Test
    fun `the speed is sent once, at the start, when the receiver takes it`() = runTest {
        var realSpeed = 1.0
        var seconds = 0.0
        var measuredAt = 0L
        val sent = mutableListOf<Double>()

        ensureSpeed(
            speed = 2.0,
            nowMs = { currentTime },
            position = {
                seconds += (currentTime - measuredAt) / 1000.0 * realSpeed
                measuredAt = currentTime
                seconds
            },
            setSpeed = {
                sent += it
                realSpeed = it
            },
        )

        assertEquals(listOf(1.99, 2.0), sent)
    }
}
