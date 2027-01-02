package eu.kanade.presentation.updates.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

private val TouchTarget = 48.dp
private val BadgeSize = 26.dp
private val BadgeInset = 5.dp
private const val INDICATOR_SCALE = 0.65f

/**
 * Download indicator drawn small over a cover, on a dark translucent circle that sits [BadgeInset] from
 * the top right corner of the card, level with the pills on the other side. Place it at `TopEnd` with no
 * outer padding: the touch area extends into the corner, and only what is drawn is scaled down.
 */
@Composable
fun UpdateDownloadIndicatorBadge(
    modifier: Modifier = Modifier,
    indicator: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.size(TouchTarget),
        contentAlignment = Alignment.TopEnd,
    ) {
        Box(
            modifier = Modifier
                .padding(top = BadgeInset, end = BadgeInset)
                .size(BadgeSize)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = INDICATOR_SCALE
                    scaleY = INDICATOR_SCALE
                },
                contentAlignment = Alignment.Center,
            ) {
                // The shared indicator draws in onSurfaceVariant, too dim on the dark badge over a cover.
                MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(onSurfaceVariant = Color.White)) {
                    indicator()
                }
            }
        }
    }
}
