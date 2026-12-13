package eu.kanade.tachiyomi.ui.player.utils

import eu.kanade.tachiyomi.ui.player.VideoAspect
import `is`.xyz.mpv.MPV

/**
 * Applies [aspect] to mpv's video output.
 *
 * @param surfaceAspect width / height of the surface mpv renders into. Only [VideoAspect.Stretch]
 *   depends on it, so it must be re-applied whenever the surface is resized (fold, rotation, tabletop).
 */
fun MPV.applyVideoAspect(aspect: VideoAspect, surfaceAspect: Double) {
    val panscan = if (aspect == VideoAspect.Crop) 1.0 else 0.0
    setPropertyDouble("panscan", panscan)
    // mpv deprecated -1 for "keep the video's own aspect" in favor of "no"
    if (aspect == VideoAspect.Stretch) {
        setPropertyDouble("video-aspect-override", surfaceAspect)
    } else {
        setPropertyString("video-aspect-override", "no")
    }
}
