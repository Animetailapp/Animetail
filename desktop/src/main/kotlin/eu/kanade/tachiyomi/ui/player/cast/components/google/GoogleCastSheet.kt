package eu.kanade.tachiyomi.ui.player.cast.components.google

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.player.CastSessionManager
import eu.kanade.tachiyomi.ui.player.cast.components.CastSheet
import eu.kanade.tachiyomi.ui.player.cast.direct.DiscoveredCastDevice

@Composable
fun GoogleCastSheet(
    onSelectDevice: (DiscoveredCastDevice) -> Unit,
    onDismiss: () -> Unit,
    onOpenControls: () -> Unit = onDismiss,
    onSendVideo: (() -> Unit)? = null,
) {
    val state by CastSessionManager.state.collectAsState()
    val connectedDirect by CastSessionManager.directCastController.connectedDevice.collectAsState()
    val connected = connectedDirect != null || state.connectedDevice != null
    CastSheet(onDismiss = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GoogleCastHero(
                connected = connected,
                searching = state.scanning,
                onSearchAgain = { CastSessionManager.scanDevices() },
            )
            state.directCastDevices.forEach { device ->
                GoogleCastDeviceTile(
                    name = device.name,
                    subtitle = "${device.host}:${device.port}",
                    onClick = { onSelectDevice(device) },
                )
            }
            if (connected) {
                GoogleCastActions(
                    onOpenControls = onOpenControls,
                    onSendVideo = onSendVideo,
                    onChooseQuality = null,
                    onDisconnect = {
                        if (connectedDirect != null) {
                            CastSessionManager.directCastController.disconnect()
                        } else {
                            CastSessionManager.disconnect()
                        }
                    },
                )
            }
        }
    }
}
