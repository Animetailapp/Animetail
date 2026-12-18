package eu.kanade.tachiyomi.ui.player.cast.components.sheet

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CastConnected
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
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** Where a device stands, as its card describes it. */
internal enum class CastDeviceStatus { AVAILABLE, CONNECTING, CONNECTED }

/** One receiver: its name, whether it is connected, and what tapping it does. */
@Composable
internal fun CastDeviceCard(
    name: String,
    type: String,
    status: CastDeviceStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val connected = status == CastDeviceStatus.CONNECTED
    val pickable = enabled || status != CastDeviceStatus.AVAILABLE
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled && status != CastDeviceStatus.CONNECTING,
        // While another device connects this one can't be picked, and looks it.
        modifier = modifier.fillMaxWidth().alpha(if (pickable) 1f else DISABLED_ALPHA),
        shape = RoundedCornerShape(16.dp),
        color = if (connected) scheme.primaryContainer else scheme.surfaceContainerHigh,
        contentColor = if (connected) scheme.onPrimaryContainer else scheme.onSurface,
        border = if (connected) BorderStroke(1.dp, scheme.primary) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            DeviceIcon(connected)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = type,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (connected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                )
                status.description?.let {
                    Text(
                        text = stringResource(it),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (connected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                    )
                }
            }
            when (status) {
                CastDeviceStatus.CONNECTING ->
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)

                CastDeviceStatus.CONNECTED -> Unit

                CastDeviceStatus.AVAILABLE -> if (pickable) TapToConnectHint()
            }
        }
    }
}

@Composable
private fun DeviceIcon(connected: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (connected) scheme.primary else scheme.surfaceVariant,
        contentColor = if (connected) scheme.onPrimary else scheme.onSurfaceVariant,
    ) {
        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Icon(if (connected) Icons.Default.CastConnected else Icons.Default.Tv, contentDescription = null)
        }
    }
}

/** The status line under a device's name; an available device shows [TapToConnectHint] instead. */
internal val CastDeviceStatus.description
    get() = when (this) {
        CastDeviceStatus.AVAILABLE -> null
        CastDeviceStatus.CONNECTING -> TLMR.strings.cast_status_connecting
        CastDeviceStatus.CONNECTED -> TLMR.strings.cast_device_connected
    }

/** Material's opacity for disabled content. */
internal const val DISABLED_ALPHA = 0.38f
