package eu.kanade.tachiyomi.ui.player.controls

import eu.kanade.tachiyomi.ui.player.controls.components.MAX_SPEED
import eu.kanade.tachiyomi.ui.player.controls.components.MIN_SPEED
import eu.kanade.tachiyomi.ui.player.controls.components.SPEED_STEP
import kotlin.math.ceil
import kotlin.math.floor

/**
 * How many [SPEED_STEP]s a swipe across the full width of the player covers in speed mode. 12 steps
 * is 3x, so a full swipe from 1x reaches the 4x maximum, while one step still needs a deliberate
 * movement (about 200px on a 2400px wide landscape phone).
 */
internal const val SPEED_SWIPE_STEPS_PER_WIDTH = 12

/**
 * The playback speed for a horizontal swipe of [dragDistancePx] (positive to the right) that started
 * at [startSpeed], moving one [SPEED_STEP] per [stepWidthPx] of travel, clamped to [MIN_SPEED]..[MAX_SPEED].
 *
 * A start speed between steps (for example 1.1x from the speed sheet) is kept until the swipe covers a
 * full step, which then lands on the next step in the swipe's direction (1.25x or 1x).
 */
internal fun speedForSwipe(startSpeed: Float, dragDistancePx: Float, stepWidthPx: Float): Float {
    val steps = (dragDistancePx / stepWidthPx).toInt()
    if (steps == 0) return startSpeed
    // Tolerance for start speeds that are a step apart from float rounding (e.g. 1.4999999x).
    val stepsAtStart = startSpeed / SPEED_STEP
    val baseStep = if (steps > 0) floor(stepsAtStart + STEP_TOLERANCE) else ceil(stepsAtStart - STEP_TOLERANCE)
    return ((baseStep + steps) * SPEED_STEP).coerceIn(MIN_SPEED, MAX_SPEED)
}

private const val STEP_TOLERANCE = 1e-3f
