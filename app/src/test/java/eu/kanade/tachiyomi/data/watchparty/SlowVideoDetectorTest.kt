package eu.kanade.tachiyomi.data.watchparty

import eu.kanade.tachiyomi.data.watchparty.sync.SlowVideoDetector
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SlowVideoDetectorTest {
    private val detector = SlowVideoDetector()
    private var now = 0L

    private fun pass(
        seconds: Int,
        isLoading: Boolean = false,
        isExpected: Boolean = false,
        behind: Long? = 0,
    ): Boolean {
        var isSlow = false
        repeat(seconds * 2) {
            now += 500
            isSlow = detector.check(now, isLoading, isExpected, behind)
        }
        return isSlow
    }

    private fun stall(): Boolean {
        pass(3, isLoading = true)
        return pass(5)
    }

    @Test
    fun `a video that loads again and again is slow until it goes well for a while`() {
        assertFalse(stall())
        assertFalse(stall())
        assertTrue(stall())
        assertFalse(pass(130))
    }

    @Test
    fun `it's also slow when it takes long to load or stays far behind`() {
        assertFalse(pass(20, isLoading = true))
        assertTrue(pass(6, isLoading = true))
        detector.reset()
        assertFalse(pass(15, behind = 12_000))
        assertTrue(pass(6, behind = 12_000))
    }

    @Test
    fun `moving the video isn't being slow`() {
        repeat(5) {
            pass(3, isLoading = true, isExpected = true)
            assertFalse(pass(5))
        }
    }

    @Test
    fun `once answered it isn't said again for some minutes`() {
        repeat(3) { stall() }
        detector.onAnswered(now)
        repeat(4) { assertFalse(stall()) }
        pass(300)
        stall()
        stall()
        assertTrue(stall())
    }
}
