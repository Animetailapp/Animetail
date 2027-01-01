package eu.kanade.tachiyomi.ui.player.utils

import com.animetail.desktop.core.PlayerAspectMode

/**
 * Pure JVM helper computing mpv `panscan` and `video-aspect-override` properties for an aspect mode.
 */
object VideoAspectMpv {
    fun propertiesFor(aspect: PlayerAspectMode, surfaceAspect: Double): Map<String, String> = when (aspect) {
        PlayerAspectMode.CROP -> mapOf(
            "panscan" to "1.0",
            "video-aspect-override" to "no",
        )

        PlayerAspectMode.STRETCH -> mapOf(
            "panscan" to "0.0",
            "video-aspect-override" to surfaceAspect.toString(),
        )

        else -> mapOf(
            "panscan" to "0.0",
            "video-aspect-override" to "no",
        )
    }
}
