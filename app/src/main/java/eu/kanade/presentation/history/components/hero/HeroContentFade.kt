package eu.kanade.presentation.history.components.hero

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

private val ClipEdgeFade = 48.dp

/**
 * Gives the hero a soft top edge as it scrolls under the tabs. The list is clipped right below them while the art
 * behind keeps going up, so the cut would otherwise be hard against the art.
 */
fun Modifier.heroContentFade(scroll: HeroScrollState): Modifier = this
    .graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
    }
    .drawWithContent {
        drawContent()
        val clipLine = scroll.scrolled.toFloat()
        val fade = clipLine.coerceAtMost(ClipEdgeFade.toPx())
        if (fade > 0f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black),
                    startY = clipLine,
                    endY = clipLine + fade,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
    }
