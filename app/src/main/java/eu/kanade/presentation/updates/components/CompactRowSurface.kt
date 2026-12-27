package eu.kanade.presentation.updates.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import eu.kanade.presentation.components.BlurredCover

// Tinted with the surface instead of black, so the texts and icons keep the colors of the theme.
private const val BLUR_SCRIM_ALPHA = 0.62f

/** Background of a compact row: a plain surface, or the blurred [cover] when [design] asks for it. */
@Composable
internal fun CompactRowSurface(
    cover: Any?,
    design: CompactRowDesign,
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    Box(modifier = modifier.fillMaxWidth().clip(shape).background(surface)) {
        if (design.blurredBackground) {
            BlurredCover(cover, scrim = surface.copy(alpha = BLUR_SCRIM_ALPHA), modifier = Modifier.matchParentSize())
        }
        content()
    }
}
