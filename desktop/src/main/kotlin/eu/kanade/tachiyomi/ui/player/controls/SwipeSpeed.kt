package eu.kanade.tachiyomi.ui.player.controls

import kotlin.math.ceil
import kotlin.math.floor

internal const val MIN_SPEED = 0.25f
internal const val MAX_SPEED = 4.0f
internal const val SPEED_STEP = 0.25f

/**
 * How many [SPEED_STEP]s a swipe across the full width of the player covers in speed mode. 12 steps
 * is 3x, so a full swipe from 1x reaches the 4x maximum, while one step still needs a deliberate
 * movement.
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
    if (stepWidthPx <= 0f) return startSpeed.coerceIn(MIN_SPEED, MAX_SPEED)
    val steps = (dragDistancePx / stepWidthPx).toInt()
    if (steps == 0) return startSpeed.coerceIn(MIN_SPEED, MAX_SPEED)
    val stepsAtStart = startSpeed / SPEED_STEP
    val baseStep = if (steps > 0) floor(stepsAtStart + STEP_TOLERANCE) else ceil(stepsAtStart - STEP_TOLERANCE)
    return ((baseStep + steps) * SPEED_STEP).coerceIn(MIN_SPEED, MAX_SPEED)
}

private const val STEP_TOLERANCE = 1e-3f
