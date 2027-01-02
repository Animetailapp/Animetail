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
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.CastNoDevicesFound
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.LostCastCard
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.castDeviceType
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaDevices
import eu.kanade.tachiyomi.ui.player.cast.dlna.availableCount
import eu.kanade.tachiyomi.ui.player.cast.dlna.rememberDlnaPicker
import eu.kanade.tachiyomi.ui.player.cast.openCastControls
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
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
    val playbackStatus by castManager.playbackStatus.collectAsState()
    val castState by castManager.castState.collectAsState()
    val isScanning by castManager.isScanning.collectAsState()
    val connected = castState == CastManager.CastState.CONNECTED
    val dlna = rememberDlnaPicker(viewModel, castManager)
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
                LostCastCard(onControlsOpened = onDismissRequest)
                val connectedDevice = devices.firstOrNull { it.isConnected }
                if (connected && connectedDevice != null) {
                    GoogleCastNowPlayingCard(
                        deviceName = connectedDevice.name,
                        nowPlaying = nowPlaying,
                        status = playbackStatus,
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
                val availableDeviceCount = otherDevices.size + dlna.availableCount
                if (availableDeviceCount > 0) {
                    Text(
                        text = pluralStringResource(
                            TLMR.plurals.cast_devices_available,
                            availableDeviceCount,
                            availableDeviceCount,
                        ),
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
                        enabled = castState != CastManager.CastState.CONNECTING && dlna?.isConnecting != true,
                        onClick = {
                            dlna?.releaseForCast()
                            castManager.connectToDevice(device.id)
                        },
                    )
                }
                if (dlna != null) {
                    DlnaDevices(dlna, onPicked = onDismissRequest) { name, type, status, enabled, onClick ->
                        GoogleCastDeviceTile(
                            name = name,
                            type = type,
                            status = status,
                            enabled = enabled,
                            onClick = onClick,
                        )
                    }
                }
                if (devices.isEmpty() && dlna?.isEmpty != false && !searching) {
                    CastNoDevicesFound(onSearchAgain = searchAgain, onAddByIp = null)
                }
            }
        }
    }

    if (connected && showQualityDialog && viewModel != null) {
        CastQualityDialog(viewModel = viewModel, castManager = castManager, onDismiss = { showQualityDialog = false })
    }
}
