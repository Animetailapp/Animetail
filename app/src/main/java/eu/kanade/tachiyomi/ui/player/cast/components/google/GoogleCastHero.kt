package eu.kanade.tachiyomi.ui.player.cast.components.google

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** Top of the Google Cast sheet: the cast mark, pulsing while it searches, and what to do. */
@Composable
internal fun GoogleCastHero(
    connected: Boolean,
    searching: Boolean,
    onSearchAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(colors.surfaceContainerHigh)
            // A faint tint of the theme's primary over the surface keeps the text readable in any theme.
            .background(Brush.horizontalGradient(listOf(colors.primary.copy(alpha = 0.18f), Color.Transparent)))
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CastMark(connected = connected, pulsing = searching)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(TLMR.strings.google_cast_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.onSurface,
            )
            Text(
                text = stringResource(
                    if (searching) TLMR.strings.cast_searching_devices else TLMR.strings.google_cast_sheet_subtitle,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
        FilledTonalIconButton(onClick = onSearchAgain, enabled = !searching) {
            Icon(Icons.Default.Refresh, contentDescription = stringResource(TLMR.strings.cast_search_again))
        }
    }
}

@Composable
private fun CastMark(connected: Boolean, pulsing: Boolean) {
    val ringColor = MaterialTheme.colorScheme.primary
    val pulse by rememberInfiniteTransition(label = "cast-search").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "cast-search-ring",
    )
    Box(
        modifier = Modifier
            .size(56.dp)
            .drawBehind {
                if (!pulsing) return@drawBehind
                val radius = size.minDimension / 2 * (1f + pulse * 0.6f)
                drawCircle(ringColor.copy(alpha = 1f - pulse), radius = radius, style = Stroke(width = 3.dp.toPx()))
            }
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (connected) Icons.Default.CastConnected else Icons.Default.Cast,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
        )
    }
}
