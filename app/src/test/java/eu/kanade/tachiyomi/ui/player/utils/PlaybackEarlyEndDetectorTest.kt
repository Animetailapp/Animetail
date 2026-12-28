package eu.kanade.tachiyomi.ui.player.utils

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class PlaybackEarlyEndDetectorTest {

    private val detector = PlaybackEarlyEndDetector(maxJumpSeconds = 30f, endMarginSeconds = 60f)

    private val duration = 1419.6f

    @BeforeEach
    fun resumeAt326() {
        detector.start()
        detector.onPlaybackRestart(326f, duration)
    }

    @Test
    fun `playing to the end is a real end`() {
        (327..1419).forEach { assertTrue(detector.onPosition(it.toFloat(), duration)) }

        assertFalse(detector.endedEarly(duration))
    }

    @Test
    fun `mpv jumping to the last frame by itself is an early end`() {
        detector.onPosition(329f, duration)

        assertFalse(detector.onPosition(1419f, duration))
        assertFalse(detector.onPosition(1419f, duration))
        assertTrue(detector.endedEarly(duration))
    }

    @Test
    fun `the jump is caught when its playback restart comes first`() {
        detector.onPosition(329f, duration)
        detector.onPlaybackRestart(1419f, duration)

        assertFalse(detector.onPosition(1419f, duration))
        assertTrue(detector.endedEarly(duration))
    }

    @Test
    fun `a first playback restart read after the jump is still a jump`() {
        detector.start()
        detector.onStartPosition(26f)
        detector.onPlaybackRestart(1419f, duration)

        assertTrue(detector.endedEarly(duration))
    }

    @Test
    fun `a stream that stops long before the end is an early end`() {
        (327..400).forEach { detector.onPosition(it.toFloat(), duration) }

        assertTrue(detector.endedEarly(duration))
    }

    @Test
    fun `a seek the app asked for is not a jump`() {
        detector.onSeekRequested()
        assertTrue(detector.onPosition(1400f, duration))
        detector.onPlaybackRestart(1400f, duration)
        (1401..1419).forEach { detector.onPosition(it.toFloat(), duration) }

        assertFalse(detector.endedEarly(duration))
    }

    @Test
    fun `a Lua seek of 85 seconds keeps accepting playback progress`() {
        assertTrue(detector.onPosition(411f, duration))
        detector.onPlaybackRestart(411f, duration)
        assertTrue(detector.onPosition(412f, duration))
        assertTrue(detector.onPosition(413f, duration))
    }

    @Test
    fun `a Lua seek still works when playback restart comes first`() {
        detector.onPlaybackRestart(411f, duration)

        assertTrue(detector.onPosition(411f, duration))
        assertTrue(detector.onPosition(412f, duration))
    }

    @Test
    fun `an explicit seek can recover after a jump to the end`() {
        assertFalse(detector.onPosition(1419f, duration))

        detector.onSeekRequested()
        detector.onPlaybackRestart(411f, duration)

        assertTrue(detector.onPosition(412f, duration))
    }

    @Test
    fun `the last position of the previous video is not a jump of the next one`() {
        detector.start()
        detector.onStartPosition(159f)
        detector.onPosition(1419f, duration)
        detector.onPlaybackRestart(159f, duration)

        assertTrue(detector.onPosition(160f, duration))
    }

    @Test
    fun `a new video starts clean`() {
        detector.onPosition(1419f, duration)
        detector.start()
        detector.onPlaybackRestart(0f, duration)

        assertTrue(detector.onPosition(1f, duration))
        assertFalse(detector.endedEarly(duration = 0f))
    }
}
