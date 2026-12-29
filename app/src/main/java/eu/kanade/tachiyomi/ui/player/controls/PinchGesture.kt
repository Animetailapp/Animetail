package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.unit.center
import androidx.compose.ui.unit.toOffset
import kotlin.math.abs

/**
 * Detects two-finger pinches and drags. From the second finger on, until every finger is lifted, the
 * touches are consumed, so taps, long presses and one-finger swipes don't react to them.
 *
 * @param onStart called once the fingers moved past the touch slop; returning false ignores the pinch.
 * @param onTransform receives the zoom factor, the movement and the centroid relative to the center.
 */
internal suspend fun PointerInputScope.detectPinchGestures(
    onStart: () -> Boolean,
    onTransform: (zoomChange: Float, pan: Offset, focus: Offset) -> Unit,
) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var pinching = false
        var started = false
        var accepted = false
        var zoom = 1f
        var pan = Offset.Zero
        do {
            val event = awaitPointerEvent()
            val fingers = event.changes.count { it.pressed }
            if (fingers > 1) pinching = true
            if (fingers > 1 && event.changes.count { it.pressed && it.previousPressed } > 1) {
                val zoomChange = event.calculateZoom()
                val panChange = event.calculatePan()
                if (!started) {
                    zoom *= zoomChange
                    pan += panChange
                    val zoomMotion = abs(1 - zoom) * event.calculateCentroidSize(useCurrent = false)
                    if (zoomMotion > viewConfiguration.touchSlop || pan.getDistance() > viewConfiguration.touchSlop) {
                        started = true
                        accepted = onStart()
                    }
                } else if (accepted) {
                    val centroid = event.calculateCentroid(useCurrent = false)
                    onTransform(zoomChange, panChange, centroid - size.center.toOffset())
                }
            }
            if (pinching) event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
    }
}
