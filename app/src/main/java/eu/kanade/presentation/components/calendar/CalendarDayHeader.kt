package eu.kanade.presentation.components.calendar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp

private const val HIGHLIGHT_ANIMATION_MILLIS = 300
private val HighlightOutset = 8.dp

/**
 * Title for a day inside a week, with the number of titles released that day in a small pill.
 *
 * @param highlighted flashes the header with the primary container color to draw the eye after a jump.
 */
@Composable
fun CalendarDayHeader(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(top = 12.dp, bottom = 4.dp),
) {
    val scheme = MaterialTheme.colorScheme
    val background by animateColorAsState(
        targetValue = if (highlighted) scheme.primaryContainer else scheme.primaryContainer.copy(alpha = 0f),
        animationSpec = tween(HIGHLIGHT_ANIMATION_MILLIS),
        label = "dayHeaderBackground",
    )
    val textColor by animateColorAsState(
        targetValue = if (highlighted) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        animationSpec = tween(HIGHLIGHT_ANIMATION_MILLIS),
        label = "dayHeaderText",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding)
            // Drawn past the bounds so the flash never shifts the header against the cards around it.
            .drawBehind {
                val inset = HighlightOutset.toPx()
                drawRoundRect(
                    color = background,
                    topLeft = Offset(-inset, -inset / 2),
                    size = Size(size.width + inset * 2, size.height + inset),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                )
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
        )
        Text(
            text = count.toString(),
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .padding(horizontal = 8.dp, vertical = 1.dp),
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
        )
    }
}
