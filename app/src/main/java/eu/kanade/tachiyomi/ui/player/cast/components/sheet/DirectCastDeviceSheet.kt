package eu.kanade.tachiyomi.ui.player.cast.components.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaDevices
import eu.kanade.tachiyomi.ui.player.cast.dlna.availableCount
import eu.kanade.tachiyomi.ui.player.cast.dlna.rememberDlnaPicker
import eu.kanade.tachiyomi.ui.player.cast.openCastControls
import kotlinx.coroutines.delay
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

/** [eu.kanade.tachiyomi.ui.player.cast.components.CastSheet] for the direct backend. */
@Composable
internal fun DirectCastDeviceSheet(
    castManager: CastManager,
    viewModel: PlayerViewModel?,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val devices by castManager.availableDevices.collectAsState()
    val castState by castManager.castState.collectAsState()
    val isScanning by castManager.isScanning.collectAsState()
    val connected = castState == CastManager.CastState.CONNECTED
    val dlna = rememberDlnaPicker(viewModel, castManager)
    val searching = isScanning || dlna?.searching == true
    val searchAgain: () -> Unit = {
        castManager.startDeviceDiscovery()
        dlna?.searchAgain?.invoke()
    }
    var showQualityDialog by remember { mutableStateOf(false) }
    var showIpDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        castManager.startDeviceDiscovery()
    }

    LaunchedEffect(castState) {
        if (castState == CastManager.CastState.CONNECTING) {
            delay(2000)
            if (castState != CastManager.CastState.CONNECTED) {
                castManager.startDeviceDiscovery()
            }
        }
    }

    val openControls = {
        openCastControls(context, direct = true)
        onDismissRequest()
    }

    ModalBottomSheet(onDismissRequest = onDismissRequest) {
        TachiyomiTheme {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CastSheetHeader(
                    searching = searching,
                    onSearchAgain = searchAgain,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                if (connected) {
                    ConnectedCastActions(
                        onOpenControls = openControls,
                        onSendVideo = viewModel?.let { { castManager.loadRemoteMedia() } },
                        onChooseQuality = viewModel?.let { { showQualityDialog = true } },
                        onStopCasting = {
                            castManager.endSession()
                            onDismissRequest()
                        },
                    )
                }
                LostCastCard(onControlsOpened = onDismissRequest)
                if (searching) CastSearchingIndicator()
                val availableDeviceCount = devices.count { !it.isConnected } + dlna.availableCount
                if (availableDeviceCount > 0) {
                    Text(
                        text = pluralStringResource(
                            TLMR.plurals.cast_devices_available,
                            availableDeviceCount,
                            availableDeviceCount,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                devices.forEach { device ->
                    CastDeviceCard(
                        name = device.name,
                        type = castDeviceType(device.name, device.model),
                        status = when {
                            device.isConnected -> CastDeviceStatus.CONNECTED

                            device.isSelected && castState == CastManager.CastState.CONNECTING ->
                                CastDeviceStatus.CONNECTING

                            else -> CastDeviceStatus.AVAILABLE
                        },
                        enabled = device.isConnected ||
                            (castState != CastManager.CastState.CONNECTING && dlna?.isConnecting != true),
                        onClick = {
                            if (device.isConnected) {
                                openControls()
                            } else {
                                dlna?.releaseForCast()
                                castManager.connectToDevice(device.id)
                            }
                        },
                    )
                }
                if (dlna != null) {
                    DlnaDevices(dlna, onPicked = onDismissRequest) { name, type, status, enabled, onClick ->
                        CastDeviceCard(name = name, type = type, status = status, enabled = enabled, onClick = onClick)
                    }
                }
                if (devices.isEmpty() && dlna?.isEmpty != false && !searching) {
                    CastNoDevicesFound(
                        onSearchAgain = searchAgain,
                        onAddByIp = { showIpDialog = true },
                    )
                } else if (!searching) {
                    TextButton(onClick = { showIpDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text(
                            stringResource(TLMR.strings.cast_add_device_by_ip),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
    }

    if (showIpDialog) {
        AddCastDeviceDialog(addDevice = castManager::addDeviceByIp, onDismiss = { showIpDialog = false })
    }
    if (connected && showQualityDialog && viewModel != null) {
        CastQualityDialog(
            viewModel = viewModel,
            castManager = castManager,
            onDismiss = { showQualityDialog = false },
        )
    }
}
