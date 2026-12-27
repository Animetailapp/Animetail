package eu.kanade.presentation.updates.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.BlurredCover

// Tinted with the surface instead of black, so the texts and icons keep the colors of the theme.
private const val BLUR_SCRIM_ALPHA = 0.62f

/** What a compact row is drawn on: a plain surface or the blurred [cover], shaped for its [position] in the day. */
@Composable
internal fun CompactRowSurface(
    cover: Any?,
    design: CompactRowDesign,
    position: DayPosition,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    Box(modifier = modifier.fillMaxWidth().clip(design.rowShape(position)).background(surface)) {
        if (design.blurredBackground) {
            BlurredCover(cover, scrim = surface.copy(alpha = BLUR_SCRIM_ALPHA), modifier = Modifier.matchParentSize())
        }
        content()
        if (design.hasDivider(position)) {
            HorizontalDivider(
                modifier = Modifier.align(Alignment.BottomCenter).padding(start = design.textStart, end = 16.dp),
            )
        }
    }
}
