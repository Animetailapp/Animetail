package eu.kanade.presentation.history.components.timeline

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val RailX = 20.dp
private val RailWidth = 2.dp
private val DotRadius = 5.dp

/**
 * Where timeline items start. With [showRail] the start margin leaves room for the line drawn by [timelineRail];
 * narrow phones drop it to keep the cards wide.
 */
@Immutable
data class TimelineInsets(val showRail: Boolean) {
    val start: Dp get() = if (showRail) 40.dp else 16.dp

    val horizontal: PaddingValues get() = PaddingValues(start = start, end = 16.dp)
}

/**
 * Draws the timeline line behind an item. Day headers pass [dotColor] to mark the day at [dotY]; the first day starts
 * the line there instead of at the top.
 */
fun Modifier.timelineRail(
    insets: TimelineInsets,
    lineColor: Color,
    dotColor: Color? = null,
    dotY: Dp = 0.dp,
    lineStartsAtDot: Boolean = false,
): Modifier {
    if (!insets.showRail) return this
    return drawBehind {
        val fromStart = RailX.toPx()
        val x = if (layoutDirection == LayoutDirection.Ltr) fromStart else size.width - fromStart
        val dotCenter = Offset(x, dotY.toPx())
        val lineTop = if (lineStartsAtDot) dotCenter.y else 0f
        drawLine(lineColor, Offset(x, lineTop), Offset(x, size.height), strokeWidth = RailWidth.toPx())
        if (dotColor != null) drawCircle(dotColor, DotRadius.toPx(), dotCenter)
    }
}
