package eu.kanade.presentation.history.components.timeline

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex

/**
 * How far a header must move down so it never sits above [insetPx] and is still pushed up by [nextHeaderTop].
 * Positions are on-screen, relative to the viewport's top edge. Never negative unless the next header pushes it.
 */
internal fun stickyHeaderShift(
    topOnScreen: Float,
    insetPx: Float,
    nextHeaderTop: Float?,
    headerHeight: Float,
): Float {
    val pinnedTop = maxOf(topOnScreen, insetPx)
    val shownTop = if (nextHeaderTop != null) minOf(pinnedTop, nextHeaderTop - headerHeight) else pinnedTop
    return shownTop - topOnScreen
}

/**
 * Lazy sticky headers stick to the viewport's top edge and ignore the content padding, so when tabs are pinned
 * over the list's top the stuck header ends up hidden behind them. This shifts the header down to [insetPx] in the
 * layer phase, and lets the next header push it up the way a regular sticky header is pushed.
 *
 * While pinned, [gapPx] above the header is painted with [gapColor] so the tabs' transparent bottom margin doesn't
 * show the rows scrolling underneath. The header is drawn above the rows for the same reason.
 */
fun Modifier.stickBelowTabs(
    listState: LazyListState,
    key: Any,
    insetPx: Int,
    gapPx: Int,
    gapColor: Color,
    isHeaderKey: (Any) -> Boolean,
): Modifier {
    if (insetPx <= 0) return this

    fun shiftAndTop(): Pair<Float, Float>? {
        val info = listState.layoutInfo
        val items = info.visibleItemsInfo
        val position = items.indexOfFirst { it.key == key }
        if (position < 0) return null
        val header = items[position]
        // Offsets leave out the content padding; viewportStartOffset is its negative.
        val top = (header.offset - info.viewportStartOffset).toFloat()
        val nextTop = items.drop(position + 1)
            .firstOrNull { isHeaderKey(it.key) }
            ?.let { (it.offset - info.viewportStartOffset).toFloat() }
        return stickyHeaderShift(top, insetPx.toFloat(), nextTop, header.size.toFloat()) to top
    }

    return this
        .zIndex(1f)
        .graphicsLayer { translationY = shiftAndTop()?.first ?: 0f }
        .drawBehind {
            val (shift, top) = shiftAndTop() ?: return@drawBehind
            val pinned = top + shift <= insetPx
            if (pinned && shift > 0f) {
                drawRect(gapColor, topLeft = Offset(0f, -gapPx.toFloat()), size = Size(size.width, gapPx.toFloat()))
            }
        }
}
