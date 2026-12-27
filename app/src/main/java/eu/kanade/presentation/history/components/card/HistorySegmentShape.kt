package eu.kanade.presentation.history.components.card

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.SegmentPosition

private val OuterCorner = 10.dp
private val InnerCorner = 4.dp

/** Rounds only the outer corners of a stack of rows, so neighbours read as one segmented list. */
fun segmentShape(position: SegmentPosition): RoundedCornerShape = when (position) {
    SegmentPosition.Single -> RoundedCornerShape(OuterCorner)
    SegmentPosition.First -> RoundedCornerShape(OuterCorner, OuterCorner, InnerCorner, InnerCorner)
    SegmentPosition.Middle -> RoundedCornerShape(InnerCorner)
    SegmentPosition.Last -> RoundedCornerShape(InnerCorner, InnerCorner, OuterCorner, OuterCorner)
}
