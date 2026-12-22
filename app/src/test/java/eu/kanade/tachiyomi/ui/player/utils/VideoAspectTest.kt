package eu.kanade.tachiyomi.ui.player.utils

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class VideoAspectTest {

    @Test
    fun `unknown size gives no aspect yet`() {
        assertNull(displayedAspect(null, 0))
        assertNull(displayedAspect(0.0, 0))
        assertFalse(isVerticalVideo(null))
    }

    @Test
    fun `portrait frame is vertical`() {
        assertEquals(0.5625, displayedAspect(0.5625, 0)!!, 1e-9)
        assertTrue(isVerticalVideo(displayedAspect(720 / 1280.0, 0)))
    }

    @Test
    fun `landscape frame is not vertical`() {
        assertFalse(isVerticalVideo(displayedAspect(16 / 9.0, 0)))
        assertFalse(isVerticalVideo(1.0))
    }

    @Test
    fun `rotation of 90 or 270 swaps the aspect`() {
        assertTrue(isVerticalVideo(displayedAspect(16 / 9.0, 90)))
        assertTrue(isVerticalVideo(displayedAspect(16 / 9.0, 270)))
        assertFalse(isVerticalVideo(displayedAspect(16 / 9.0, 180)))
        assertFalse(isVerticalVideo(displayedAspect(0.5625, 90)))
    }

    @Test
    fun `frame size decides verticality`() {
        assertNull(displayedAspect(null, 1280, 0))
        assertNull(displayedAspect(720, 0, 0))
        assertTrue(isVerticalVideo(displayedAspect(720, 1280, 0)))
        assertFalse(isVerticalVideo(displayedAspect(1920, 1080, 0)))
        assertTrue(isVerticalVideo(displayedAspect(1920, 1080, 90)))
    }
}
