package eu.kanade.presentation.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

private val TrailingFadeWidth = 24.dp

/** Fades the end of a scrolling row while more of it is off screen, hinting that it scrolls. */
fun Modifier.fadeTrailingEdge(visible: Boolean): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            if (visible) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Black, Color.Transparent),
                        startX = size.width - TrailingFadeWidth.toPx(),
                        endX = size.width,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }
        }
