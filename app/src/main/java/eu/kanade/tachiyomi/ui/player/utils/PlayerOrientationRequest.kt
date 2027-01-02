package eu.kanade.tachiyomi.ui.player.utils

import android.content.pm.ActivityInfo
import eu.kanade.tachiyomi.ui.player.PlayerOrientation

/**
 * The `requestedOrientation` for the player.
 *
 * @param videoAspect the video's display aspect ratio, used by [PlayerOrientation.Video].
 * @param keepScreenOrientation true on a near-square screen when the user lets the player skip
 *   forced rotation there: the screen stays as the user holds it and the video fits either way.
 *   [PlayerOrientation.Free] already follows the sensor and is left alone.
 */
fun PlayerOrientation.toRequestedOrientation(videoAspect: Double?, keepScreenOrientation: Boolean): Int {
    if (keepScreenOrientation && this != PlayerOrientation.Free) {
        return ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
    return when (this) {
        PlayerOrientation.Free -> ActivityInfo.SCREEN_ORIENTATION_SENSOR

        PlayerOrientation.Video -> if ((videoAspect ?: 0.0) > 1.0) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        }

        PlayerOrientation.Portrait -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        PlayerOrientation.ReversePortrait -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT

        PlayerOrientation.SensorPortrait -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT

        PlayerOrientation.Landscape -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        PlayerOrientation.ReverseLandscape -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE

        PlayerOrientation.SensorLandscape -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }
}

/**
 * The aspect ratio as displayed, or null while the video output doesn't know it yet.
 *
 * @param rawAspect mpv's `video-params/aspect`, null or ~0 until the first frame is configured.
 * @param rotation the container's rotation flag in degrees, 90 and 270 swap width and height.
 */
fun displayedAspect(rawAspect: Double?, rotation: Int): Double? {
    if (rawAspect == null || rawAspect < 0.001) return null
    return if (Math.floorMod(rotation, 180) == 90) 1.0 / rawAspect else rawAspect
}

/**
 * The aspect ratio of the decoded frame as displayed, ignoring any `video-aspect-override`.
 *
 * Stretch mode overrides the aspect with the screen's, so `video-params/aspect` can't tell whether the
 * video itself is vertical. Null until the size is known.
 */
fun displayedAspect(width: Int?, height: Int?, rotation: Int): Double? {
    if (width == null || height == null || width <= 0 || height <= 0) return null
    return displayedAspect(width / height.toDouble(), rotation)
}

/** True once the size is known and the video is taller than wide. */
fun isVerticalVideo(displayedAspect: Double?): Boolean = displayedAspect != null && displayedAspect < 1.0

/**
 * Whether the player should open in portrait before the video size is known.
 *
 * @param animeVertical the shape remembered for this anime, which wins over its source's.
 * @param sourceVertical the shape remembered for the source, used for an anime never played here.
 * @param orientationChosenInPlayer true once the user picked an orientation in the player.
 */
fun shouldStartInPortrait(
    autoPortraitEnabled: Boolean,
    orientationChosenInPlayer: Boolean,
    animeVertical: Boolean?,
    sourceVertical: Boolean?,
): Boolean {
    if (!autoPortraitEnabled || orientationChosenInPlayer) return false
    return (animeVertical ?: sourceVertical) == true
}
