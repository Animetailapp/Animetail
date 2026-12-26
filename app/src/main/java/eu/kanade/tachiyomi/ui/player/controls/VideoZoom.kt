package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import `is`.xyz.mpv.MPV
import kotlin.math.log2
import kotlin.math.pow

/**
 * Where the video is drawn, in pixels of the surface.
 *
 * @property scale how much the video is enlarged; 1 is the size the aspect mode gives it.
 * @property offset from the center of the surface to the center of the video.
 */
internal data class VideoPlacement(val scale: Float, val offset: Offset) {

    /**
     * The placement after a pinch of [zoomChange] around [focus] (relative to the center of [surface])
     * whose fingers also moved by [pan]. The point under the fingers stays under them, and the video
     * never leaves a gap that moving it could fill.
     *
     * @param videoSize size of the video at scale 1.
     */
    fun transformedBy(zoomChange: Float, pan: Offset, focus: Offset, videoSize: Size, surface: Size): VideoPlacement {
        val newScale = (scale * zoomChange).coerceIn(1f, MAX_VIDEO_ZOOM)
        val moved = focus - (focus - offset) * (newScale / scale) + pan
        val maxX = ((videoSize.width * newScale - surface.width) / 2).coerceAtLeast(0f)
        val maxY = ((videoSize.height * newScale - surface.height) / 2).coerceAtLeast(0f)
        return VideoPlacement(newScale, Offset(moved.x.coerceIn(-maxX, maxX), moved.y.coerceIn(-maxY, maxY)))
    }
}

/** Zooms and moves the video of [mpv] with the player's pinch gesture. */
class VideoZoom(private val mpv: MPV) {

    private var placement = VideoPlacement(1f, Offset.Zero)
    private var videoSize = Size.Zero
    private var surface = Size.Zero

    /** Whether a pinch changed mpv's options, which otherwise keep what the user's mpv.conf sets. */
    @Volatile
    private var changed = false

    /**
     * Reads the current placement at the start of a pinch, as the aspect mode or the surface may have
     * changed since the last one.
     *
     * @return false if no video is shown yet.
     */
    fun start(): Boolean {
        val width = mpv.getPropertyInt("osd-dimensions/w") ?: return false
        val height = mpv.getPropertyInt("osd-dimensions/h") ?: return false
        // Negative where the video is larger than the surface.
        val shownWidth = width - margin("ml") - margin("mr")
        val shownHeight = height - margin("mt") - margin("mb")
        if (width <= 0 || height <= 0 || shownWidth <= 0 || shownHeight <= 0) return false

        val scale = 2.0.pow(mpv.getPropertyDouble("video-zoom") ?: 0.0).toFloat()
        surface = Size(width.toFloat(), height.toFloat())
        videoSize = Size(shownWidth / scale, shownHeight / scale)
        placement = VideoPlacement(
            scale = scale,
            offset = Offset(
                x = (mpv.getPropertyDouble("video-pan-x") ?: 0.0).toFloat() * shownWidth,
                y = (mpv.getPropertyDouble("video-pan-y") ?: 0.0).toFloat() * shownHeight,
            ),
        )
        return true
    }

    /** Applies a step of the pinch, see [VideoPlacement.transformedBy], and returns the new scale. */
    fun transform(zoomChange: Float, pan: Offset, focus: Offset): Float {
        val next = placement.transformedBy(zoomChange, pan, focus, videoSize, surface)
        if (next != placement) {
            placement = next
            changed = true
            mpv.setPropertyDouble("video-zoom", log2(next.scale.toDouble()))
            // mpv takes the pan as a fraction of the enlarged video.
            mpv.setPropertyDouble("video-pan-x", next.offset.x.toDouble() / (videoSize.width * next.scale))
            mpv.setPropertyDouble("video-pan-y", next.offset.y.toDouble() / (videoSize.height * next.scale))
        }
        return next.scale
    }

    /** Shows the whole video again if a pinch had enlarged it. */
    fun reset() {
        if (!changed) return
        changed = false
        mpv.setPropertyDouble("video-zoom", 0.0)
        mpv.setPropertyDouble("video-pan-x", 0.0)
        mpv.setPropertyDouble("video-pan-y", 0.0)
    }

    private fun margin(side: String) = mpv.getPropertyInt("osd-dimensions/$side") ?: 0
}

private const val MAX_VIDEO_ZOOM = 4f
