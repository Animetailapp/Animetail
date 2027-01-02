package eu.kanade.presentation.updates.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Darkens the bottom of a cover so white text stays readable over any artwork. */
@Composable
fun UpdateCoverScrim(
    modifier: Modifier = Modifier,
    topAlpha: Float = 0f,
    bottomAlpha: Float = 0.9f,
) {
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                // Eased stops: a linear ramp leaves the middle too light for text over bright covers.
                0f to Color.Black.copy(alpha = topAlpha),
                0.45f to Color.Black.copy(alpha = bottomAlpha * 0.55f),
                1f to Color.Black.copy(alpha = bottomAlpha),
            ),
        ),
    )
}
