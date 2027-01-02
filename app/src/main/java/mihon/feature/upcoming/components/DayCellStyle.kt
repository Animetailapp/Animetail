package mihon.feature.upcoming.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private const val PAST_ALPHA = 0.38f

internal val DayCellShape = RoundedCornerShape(16.dp)
internal val DayCellOutline = 1.5.dp

/** Colors of one day cell: today is filled with the primary color, days with releases get the secondary container, the rest are flat. */
internal data class DayCellColors(val background: Color, val content: Color)

@Composable
internal fun dayCellColors(isToday: Boolean, isPast: Boolean, releaseCount: Int): DayCellColors {
    val colors = MaterialTheme.colorScheme
    val (background, content) = when {
        isToday -> colors.primary to colors.onPrimary
        releaseCount > 0 -> colors.secondaryContainer to colors.onSecondaryContainer
        else -> Color.Transparent to colors.onSurface
    }
    return DayCellColors(background, if (isPast && !isToday) content.copy(alpha = PAST_ALPHA) else content)
}

/** Shape, fill, outline when [isSelected], and tap handling shared by the week and month cells. */
@Composable
internal fun Modifier.dayCell(
    colors: DayCellColors,
    isToday: Boolean,
    isSelected: Boolean,
    clickable: Boolean,
    onClick: () -> Unit,
): Modifier {
    val outline = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
    return this
        .clip(DayCellShape)
        .background(colors.background)
        .then(if (isSelected) Modifier.border(BorderStroke(DayCellOutline, outline), DayCellShape) else Modifier)
        .clickable(enabled = clickable, onClick = onClick)
}
