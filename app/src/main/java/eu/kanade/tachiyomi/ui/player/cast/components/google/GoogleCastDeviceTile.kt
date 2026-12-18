package eu.kanade.tachiyomi.ui.player.cast.components.google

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.CastDeviceStatus
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.DISABLED_ALPHA
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.TapToConnectHint
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.description
import tachiyomi.presentation.core.i18n.stringResource

/** One Google Cast receiver; the connected one stands out. */
@Composable
internal fun GoogleCastDeviceTile(
    name: String,
    type: String,
    status: CastDeviceStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val connected = status == CastDeviceStatus.CONNECTED
    val pickable = enabled || status != CastDeviceStatus.AVAILABLE
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled && status != CastDeviceStatus.CONNECTING,
        // While another device connects this one can't be picked, and looks it.
        modifier = modifier.fillMaxWidth().alpha(if (pickable) 1f else DISABLED_ALPHA),
        shape = RoundedCornerShape(20.dp),
        color = if (connected) colors.secondaryContainer else colors.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(shape = CircleShape, color = if (connected) colors.secondary else colors.surfaceContainerHighest) {
                Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Tv,
                        contentDescription = null,
                        tint = if (connected) colors.onSecondary else colors.onSurfaceVariant,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = type,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                status.description?.let {
                    Text(
                        text = stringResource(it),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            when (status) {
                CastDeviceStatus.CONNECTING -> CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                )

                CastDeviceStatus.CONNECTED -> Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = colors.secondary,
                )

                CastDeviceStatus.AVAILABLE -> if (pickable) TapToConnectHint()
            }
        }
    }
}
