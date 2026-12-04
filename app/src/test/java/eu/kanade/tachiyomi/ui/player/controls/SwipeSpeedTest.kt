package eu.kanade.tachiyomi.ui.player.controls

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

/**
 * A speed swipe moves 0.25x per step of travel from the speed it started at, stays within 0.25x to 4x,
 * and only leaves a speed between steps once the finger has covered a full step.
 */
class SwipeSpeedTest {

    @ParameterizedTest(name = "{0}x, {1}px -> {2}x")
    @CsvSource(
        // Less than a step either way keeps the speed.
        "1.0, 0, 1.0",
        "1.0, 99, 1.0",
        "1.0, -99, 1.0",
        // One step per 100px, counted from where the swipe started.
        "1.0, 100, 1.25",
        "1.0, 250, 1.5",
        "1.5, -300, 0.75",
        "1.0, -100, 0.75",
        // Clamped to 0.25x..4x.
        "3.75, 500, 4.0",
        "1.0, 10000, 4.0",
        "0.5, -500, 0.25",
        "4.0, 100, 4.0",
        // A speed between steps moves to the next step in the swipe's direction.
        "1.1, 50, 1.1",
        "1.1, 100, 1.25",
        "1.1, 200, 1.5",
        "1.1, -100, 1.0",
        "1.1, -200, 0.75",
        // Float rounding just below or above a step still counts as being on it.
        "1.4999, 100, 1.75",
        "1.5001, -100, 1.25",
    )
    fun `speed for a swipe`(startSpeed: Float, dragDistancePx: Float, expected: Float) {
        assertEquals(expected, speedForSwipe(startSpeed, dragDistancePx, stepWidthPx = 100f))
    }
}
