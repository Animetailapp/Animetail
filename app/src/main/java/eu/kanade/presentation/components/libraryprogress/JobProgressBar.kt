package eu.kanade.presentation.components.libraryprogress

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Rounded progress bar of the banner; indeterminate when [fraction] is `null`.
 */
@Composable
internal fun JobProgressBar(
    fraction: Float?,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    rounded: Boolean = true,
) {
    val barModifier = modifier
        .fillMaxWidth()
        .height(height)
        .then(if (rounded) Modifier.clip(RoundedCornerShape(height / 2)) else Modifier)
    val trackColor = color.copy(alpha = 0.16f)
    val strokeCap = if (rounded) StrokeCap.Round else StrokeCap.Butt
    if (fraction == null) {
        LinearProgressIndicator(modifier = barModifier, color = color, trackColor = trackColor, strokeCap = strokeCap)
        return
    }
    val animatedFraction by animateFloatAsState(fraction, label = "fraction")
    LinearProgressIndicator(
        progress = { animatedFraction },
        modifier = barModifier,
        color = color,
        trackColor = trackColor,
        strokeCap = strokeCap,
        drawStopIndicator = {},
    )
}
