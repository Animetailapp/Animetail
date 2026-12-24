package eu.kanade.presentation.history.components.hero

import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.absoluteValue

private const val SIDE_SCALE = 0.88f
private const val SIDE_ALPHA = 0.6f
private val CenteredElevation = 12.dp
private val CardShape = RoundedCornerShape(24.dp)

/** Shrinks, fades and drops the shadow of a page as it leaves the center, following the drag. */
fun Modifier.coverFlowEffect(pagerState: PagerState, page: Int): Modifier = graphicsLayer {
    val distance = (pagerState.currentPage - page + pagerState.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
    val scale = lerp(1f, SIDE_SCALE, distance)
    scaleX = scale
    scaleY = scale
    alpha = lerp(1f, SIDE_ALPHA, distance)
    shadowElevation = lerp(CenteredElevation.toPx(), 0f, distance)
    shape = CardShape
    clip = true
}
