package eu.kanade.tachiyomi.ui.player.cast.components.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.cast.components.CastSheet
import eu.kanade.tachiyomi.ui.player.cast.direct.DiscoveredCastDevice

@Composable
fun DirectCastDeviceSheet(
    devices: List<DiscoveredCastDevice>,
    onSelectDevice: (DiscoveredCastDevice) -> Unit,
    onDismiss: () -> Unit,
    searching: Boolean = false,
    connectedDeviceId: String? = null,
    onSearchAgain: () -> Unit = {},
    onAddByIp: (() -> Unit)? = null,
    onOpenControls: (() -> Unit)? = null,
    onSendVideo: (() -> Unit)? = null,
    onStopCasting: (() -> Unit)? = null,
) {
    CastSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CastSheetHeader(
                searching = searching,
                onSearchAgain = onSearchAgain,
            )
            if (searching) {
                CastSearchingIndicator()
            }
            if (devices.isEmpty() && !searching) {
                CastNoDevicesFound(
                    onSearchAgain = onSearchAgain,
                    onAddByIp = onAddByIp,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(devices, key = { "${it.host}:${it.port}" }) { device ->
                        val status = if (connectedDeviceId == device.id) {
                            CastDeviceStatus.CONNECTED
                        } else {
                            CastDeviceStatus.AVAILABLE
                        }
                        CastDeviceCard(
                            name = device.name,
                            type = castDeviceType(name = device.name, model = device.model, dlna = false),
                            status = status,
                            onClick = { onSelectDevice(device) },
                        )
                    }
                }
            }
            if (connectedDeviceId != null && onOpenControls != null && onStopCasting != null) {
                ConnectedCastActions(
                    onOpenControls = onOpenControls,
                    onSendVideo = onSendVideo,
                    onChooseQuality = null,
                    onStopCasting = onStopCasting,
                )
            }
        }
    }
}
