package mihon.feature.upcoming.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.withFrameNanos

private const val LEAD_IN_ITEMS = 2
private const val SCROLL_DURATION_MILLIS = 550

/**
 * Glides to [index] with an eased, visible motion.
 *
 * A far target is first brought just off screen with an instant jump: items that aren't laid out have no
 * known position, and `animateScrollToItem` over a long distance runs too fast to follow.
 */
suspend fun LazyListState.smoothScrollToItem(index: Int) {
    val current = firstVisibleItemIndex
    if (index != current && layoutInfo.visibleItemsInfo.none { it.index == index }) {
        scrollToItem(if (index > current) (index - LEAD_IN_ITEMS).coerceAtLeast(0) else index + LEAD_IN_ITEMS)
        // The jump only lands on the next layout pass; positions are read from that frame.
        withFrameNanos { }
    }
    val target = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
    if (target == null) {
        animateScrollToItem(index)
        return
    }
    animateScrollBy(
        value = target.offset.toFloat(),
        animationSpec = tween(SCROLL_DURATION_MILLIS, easing = FastOutSlowInEasing),
    )
}
