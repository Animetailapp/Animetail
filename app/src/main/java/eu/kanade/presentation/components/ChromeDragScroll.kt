package eu.kanade.presentation.components

import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Vertical drags on the chrome scroll [target] as if they happened on it, going through [chromeScroll] first so the
 * chrome still collapses. The chrome is drawn above the pager, so its list never sees them.
 *
 * The chrome moves while the page scrolls, so a stock `scrollable` would measure the finger in a space that slides along
 * with it and cancel part of every delta. The drag is tracked in root coordinates instead.
 */
fun Modifier.chromeDragScroll(target: ScrollableState?, chromeScroll: TabChromeScrollState): Modifier =
    if (target == null) {
        this
    } else {
        composed {
            var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
            val fling = ScrollableDefaults.flingBehavior()
            this
                .onGloballyPositioned { coordinates = it }
                .pointerInput(target, chromeScroll, fling) {
                    coroutineScope {
                        var flingJob: Job? = null
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            flingJob?.cancel()
                            val rootOf = { local: Offset -> coordinates?.localToRoot(local) ?: local }
                            val start = rootOf(down.position)
                            val tracker = VelocityTracker()
                            var last = start
                            var dragging = false
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                val position = rootOf(change.position)
                                if (!dragging) {
                                    if (change.isConsumed) break
                                    dragging = startsVerticalDrag(position - start, viewConfiguration.touchSlop)
                                    if (!dragging) continue
                                    last = position
                                }
                                tracker.addPosition(change.uptimeMillis, position)
                                if (change.positionChanged()) {
                                    dragBy(position.y - last.y, target, chromeScroll)
                                    change.consume()
                                }
                                last = position
                            }
                            if (dragging) {
                                val velocity = tracker.calculateVelocity().y
                                flingJob = launchFling(velocity, target, chromeScroll, fling)
                            }
                        }
                    }
                }
        }
    }

/** True once the finger moved [slop] vertically and more up or down than sideways. */
internal fun startsVerticalDrag(movement: Offset, slop: Float): Boolean =
    abs(movement.y) > slop && abs(movement.y) > abs(movement.x)

/** Hands [fingerDelta] to the chrome first and what it leaves to the page, like the list's own nested scroll. */
private fun dragBy(fingerDelta: Float, target: ScrollableState, chromeScroll: TabChromeScrollState) {
    val consumedByChrome = chromeScroll.onPreScroll(Offset(0f, fingerDelta), NestedScrollSource.UserInput).y
    target.dispatchRawDelta(-(fingerDelta - consumedByChrome))
}

private fun CoroutineScope.launchFling(
    fingerVelocity: Float,
    target: ScrollableState,
    chromeScroll: TabChromeScrollState,
    fling: FlingBehavior,
): Job = launch {
    target.scroll {
        val page = this
        val feedingChrome = object : ScrollScope {
            override fun scrollBy(pixels: Float): Float {
                val consumedByChrome = chromeScroll.onPreScroll(Offset(0f, -pixels), NestedScrollSource.SideEffect).y
                return -consumedByChrome + page.scrollBy(pixels + consumedByChrome)
            }
        }
        with(fling) { feedingChrome.performFling(-fingerVelocity) }
    }
    chromeScroll.onPostFling(Velocity.Zero, Velocity.Zero)
}
