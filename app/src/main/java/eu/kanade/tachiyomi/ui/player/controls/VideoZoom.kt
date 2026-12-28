package eu.kanade.tachiyomi.ui.player.controls

import android.os.SystemClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import `is`.xyz.mpv.MPV
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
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

    /** The placement [elapsedMs] later on the way to [target], slowing down as it gets close. */
    fun movedTowards(target: VideoPlacement, elapsedMs: Long): VideoPlacement {
        val isClose =
            abs(target.scale - scale) < CLOSE_SCALE && (target.offset - offset).getDistance() < CLOSE_OFFSET_PX
        if (isClose) return target
        val fraction = 1 - exp(-elapsedMs / GLIDE_TIME_MS)
        return VideoPlacement(scale + (target.scale - scale) * fraction, lerp(offset, target.offset, fraction))
    }

    companion object {
        val Whole = VideoPlacement(1f, Offset.Zero)
    }
}

/**
 * Zooms and moves the video of [mpv] with the player's pinch gesture. The video glides to where the fingers
 * ask, off the main thread, because setting mpv's options waits for its core.
 */
class VideoZoom(private val mpv: MPV, scope: CoroutineScope) {

    private val target = MutableStateFlow(VideoPlacement.Whole)

    @Volatile
    private var shown = VideoPlacement.Whole

    @Volatile
    private var videoSize = Size.Zero
    private var surface = Size.Zero

    private val _isZoomed = MutableStateFlow(false)
    val isZoomed = _isZoomed.asStateFlow()

    init {
        scope.launch(Dispatchers.Default) {
            var lastStepAt = 0L
            target.collectLatest { placement ->
                while (shown != placement) {
                    val now = SystemClock.uptimeMillis()
                    // The time since the previous glide isn't part of this one.
                    shown = shown.movedTowards(placement, (now - lastStepAt).coerceAtMost(FRAME_MS))
                    lastStepAt = now
                    show(shown)
                    delay(FRAME_MS)
                }
            }
        }
    }

    /**
     * Reads the current placement at the start of a pinch, as the aspect mode or the surface may have
     * changed since the last one.
     *
     * @return false if no video is shown yet.
     */
    fun start(): Boolean {
        // mpv is still behind the target, which is where this pinch continues from.
        if (shown != target.value) return true
        val width = mpv.getPropertyInt("osd-dimensions/w") ?: return false
        val height = mpv.getPropertyInt("osd-dimensions/h") ?: return false
        // Negative where the video is larger than the surface.
        val shownWidth = width - margin("ml") - margin("mr")
        val shownHeight = height - margin("mt") - margin("mb")
        if (width <= 0 || height <= 0 || shownWidth <= 0 || shownHeight <= 0) return false

        val scale = 2.0.pow(mpv.getPropertyDouble("video-zoom") ?: 0.0).toFloat()
        surface = Size(width.toFloat(), height.toFloat())
        videoSize = Size(shownWidth / scale, shownHeight / scale)
        val current = VideoPlacement(
            scale = scale,
            offset = Offset(
                x = (mpv.getPropertyDouble("video-pan-x") ?: 0.0).toFloat() * shownWidth,
                y = (mpv.getPropertyDouble("video-pan-y") ?: 0.0).toFloat() * shownHeight,
            ),
        )
        shown = current
        target.value = current
        return true
    }

    /** Applies a step of the pinch, see [VideoPlacement.transformedBy], and returns the new scale. */
    fun transform(zoomChange: Float, pan: Offset, focus: Offset): Float {
        val next = target.value.transformedBy(zoomChange, pan, focus, videoSize, surface)
        target.value = next
        _isZoomed.value = next.scale > 1f || next.offset.getDistance() > 0f
        return next.scale
    }

    /** Shows the whole video again if a pinch had enlarged or moved it. */
    fun reset() {
        // Otherwise mpv keeps the zoom the user's mpv.conf may set.
        if (!_isZoomed.value) return
        target.value = VideoPlacement.Whole
        _isZoomed.value = false
    }

    private fun show(placement: VideoPlacement) {
        mpv.setPropertyDouble("video-zoom", log2(placement.scale.toDouble()))
        // mpv takes the pan as a fraction of the enlarged video.
        mpv.setPropertyDouble("video-pan-x", placement.offset.x.toDouble() / (videoSize.width * placement.scale))
        mpv.setPropertyDouble("video-pan-y", placement.offset.y.toDouble() / (videoSize.height * placement.scale))
    }

    private fun margin(side: String) = mpv.getPropertyInt("osd-dimensions/$side") ?: 0
}

private const val MAX_VIDEO_ZOOM = 4f

private const val FRAME_MS = 8L

/** Time to cover about two thirds of the way: enough to hide the steps of the touches without trailing the fingers. */
private const val GLIDE_TIME_MS = 50f

private const val CLOSE_SCALE = 0.001f
private const val CLOSE_OFFSET_PX = 0.5f
