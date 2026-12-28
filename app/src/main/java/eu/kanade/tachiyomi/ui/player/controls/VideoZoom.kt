package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import `is`.xyz.mpv.MPV
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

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

    companion object {
        val Whole = VideoPlacement(1f, Offset.Zero)
    }
}

/**
 * Where the pinch gesture puts the video. The player's view is what gets enlarged and moved: mpv places the video
 * in whole pixels of the source and only draws it again with the next frame, so its own zoom moves in jumps.
 */
internal class VideoZoom(private val mpv: MPV) {

    private val _placement = MutableStateFlow(VideoPlacement.Whole)
    val placement = _placement.asStateFlow()

    private val _isZoomed = MutableStateFlow(false)
    val isZoomed = _isZoomed.asStateFlow()

    private var videoSize = Size.Zero
    private var surface = Size.Zero

    /**
     * Measures the video at the start of a pinch, as the aspect mode or the surface may have changed since
     * the last one.
     *
     * @return false if no video is shown yet.
     */
    fun start(): Boolean {
        val width = mpv.getPropertyInt("osd-dimensions/w") ?: return false
        val height = mpv.getPropertyInt("osd-dimensions/h") ?: return false
        // Margins are negative where mpv crops the video, and what it crops isn't in the view to be moved into sight.
        val shownWidth = width - margin("ml") - margin("mr")
        val shownHeight = height - margin("mt") - margin("mb")
        if (width <= 0 || height <= 0 || shownWidth <= 0 || shownHeight <= 0) return false

        surface = Size(width.toFloat(), height.toFloat())
        videoSize = Size(shownWidth.toFloat(), shownHeight.toFloat())
        return true
    }

    /** Applies a step of the pinch, see [VideoPlacement.transformedBy], and returns the new scale. */
    fun transform(zoomChange: Float, pan: Offset, focus: Offset): Float {
        val next = _placement.value.transformedBy(zoomChange, pan, focus, videoSize, surface)
        _placement.value = next
        _isZoomed.value = next.scale > 1f
        return next.scale
    }

    fun reset() {
        _placement.value = VideoPlacement.Whole
        _isZoomed.value = false
    }

    private fun margin(side: String) = (mpv.getPropertyInt("osd-dimensions/$side") ?: 0).coerceAtLeast(0)
}

private const val MAX_VIDEO_ZOOM = 4f
