package eu.kanade.tachiyomi.ui.player.cast.components.google

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.theme.TachiyomiTheme
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import eu.kanade.tachiyomi.ui.player.cast.components.CastQualityDialog
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.CastDeviceStatus
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.castDeviceType
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaPickerStatus
import eu.kanade.tachiyomi.ui.player.cast.dlna.rememberDlnaPicker
import eu.kanade.tachiyomi.ui.player.cast.openCastControls
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** [eu.kanade.tachiyomi.ui.player.cast.components.CastSheet] for Google Cast. */
@Composable
internal fun GoogleCastSheet(
    castManager: CastManager,
    viewModel: PlayerViewModel?,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val devices by castManager.availableDevices.collectAsState()
    val castState by castManager.castState.collectAsState()
    val isScanning by castManager.isScanning.collectAsState()
    val connected = castState == CastManager.CastState.CONNECTED
    val dlna = rememberDlnaPicker(viewModel)
    val searching = isScanning || dlna?.searching == true
    val searchAgain: () -> Unit = {
        castManager.startDeviceDiscovery()
        dlna?.searchAgain?.invoke()
    }
    val (nowPlaying, togglePlayback) = rememberGoogleCastNowPlaying(connected)
    var showQualityDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { castManager.startDeviceDiscovery() }

    val openControls = {
        openCastControls(context, direct = false)
        onDismissRequest()
    }

    ModalBottomSheet(onDismissRequest = onDismissRequest) {
        TachiyomiTheme {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GoogleCastHero(
                    connected = connected,
                    searching = searching,
                    onSearchAgain = searchAgain,
                )
                val connectedDevice = devices.firstOrNull { it.isConnected }
                if (connected && connectedDevice != null) {
                    GoogleCastNowPlayingCard(
                        deviceName = connectedDevice.name,
                        nowPlaying = nowPlaying,
                        onTogglePlayback = togglePlayback,
                        onOpenControls = openControls,
                    )
                    GoogleCastActions(
                        onOpenControls = openControls,
                        onSendVideo = viewModel?.let { { castManager.loadRemoteMedia() } },
                        onChooseQuality = viewModel?.let { { showQualityDialog = true } },
                        onDisconnect = {
                            castManager.endSession()
                            onDismissRequest()
                        },
                    )
                }
                val otherDevices = devices.filterNot { it.isConnected }
                if (dlna != null) DlnaPickerStatus(dlna)
                if (otherDevices.isNotEmpty() || !dlna?.devices.isNullOrEmpty()) {
                    Text(
                        text = stringResource(TLMR.strings.cast_available_devices),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                    )
                }
                otherDevices.forEach { device ->
                    GoogleCastDeviceTile(
                        name = device.name,
                        type = castDeviceType(device.name, device.model),
                        status = if (device.isSelected && castState == CastManager.CastState.CONNECTING) {
                            CastDeviceStatus.CONNECTING
                        } else {
                            CastDeviceStatus.AVAILABLE
                        },
                        onClick = { castManager.connectToDevice(device.id) },
                    )
                }
                dlna?.devices?.forEach { renderer ->
                    GoogleCastDeviceTile(
                        name = renderer.name,
                        type = castDeviceType(renderer.name, renderer.model, renderer.manufacturer, dlna = true),
                        status = if (renderer.endpoint == dlna.state.connecting?.endpoint) {
                            CastDeviceStatus.CONNECTING
                        } else {
                            CastDeviceStatus.AVAILABLE
                        },
                        enabled = dlna.hasVideo && !dlna.state.busy && dlna.state.renderer == null,
                        onClick = { dlna.send(renderer) },
                    )
                }
                if (devices.isEmpty() && dlna?.state?.renderer == null && dlna?.devices.isNullOrEmpty() && !searching) {
                    GoogleCastEmptyState(onSearchAgain = searchAgain)
                }
            }
        }
    }

    if (connected && showQualityDialog && viewModel != null) {
        CastQualityDialog(viewModel = viewModel, castManager = castManager, onDismiss = { showQualityDialog = false })
    }
}
