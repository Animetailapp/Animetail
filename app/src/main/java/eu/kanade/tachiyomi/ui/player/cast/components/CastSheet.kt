package eu.kanade.tachiyomi.ui.player.cast.components

import android.annotation.SuppressLint
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.theme.TachiyomiTheme
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import eu.kanade.tachiyomi.ui.player.cast.CastBackend
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@SuppressLint("StateFlowValueCalledInComposition")
@Composable
fun CastSheet(
    castManager: CastManager,
    viewModel: PlayerViewModel,
    onDismissRequest: () -> Unit,
) {
    val devices by castManager.availableDevices.collectAsState()
    val castState by castManager.castState.collectAsState()
    var showQualityDialog by remember { mutableStateOf(false) }
    var showPlayerDialog by remember { mutableStateOf(false) }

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

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
    ) {
        TachiyomiTheme {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                Text(
                    text = stringResource(TLMR.strings.cast_available_devices),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                if (castManager.backend == CastBackend.DIRECT) {
                    DirectDiscoveryStatus(castManager = castManager, hasDevices = devices.isNotEmpty())
                }
                LazyColumn(
                    modifier = Modifier.height(120.dp),
                ) {
                    items(devices) { device ->
                        ListItem(
                            leadingContent = {
                                Icon(
                                    if (device.isConnected) {
                                        Icons.Default.CastConnected
                                    } else {
                                        Icons.Default.Cast
                                    },
                                    contentDescription = null,
                                    tint = if (device.isConnected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            },
                            modifier = Modifier.clickable {
                                if (device.isConnected) {
                                    showPlayerDialog = true
                                } else {
                                    castManager.connectToDevice(device.id)
                                }
                            },
                        ) {
                            Text(
                                text = device.name,
                                style = if (device.isConnected) {
                                    MaterialTheme.typography.bodyLarge.copy(
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                } else {
                                    MaterialTheme.typography.bodyLarge
                                },
                            )
                        }
                    }
                }

                if (castState == CastManager.CastState.CONNECTED) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = { showQualityDialog = true },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            Text(stringResource(TLMR.strings.title_cast_quality))
                        }
                        FilledTonalButton(
                            onClick = { showPlayerDialog = true },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            Text(stringResource(TLMR.strings.cast_media_info))
                        }
                    }
                    FilledTonalButton(
                        onClick = { castManager.loadRemoteMedia() },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 8.dp),
                    ) {
                        Text(stringResource(TLMR.strings.cast_send_again))
                    }

                    val queueItems by castManager.queueItems.collectAsState()
                    if (queueItems.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(TLMR.strings.queue),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        LazyColumn(
                            modifier = Modifier.height(120.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            items(queueItems) { item ->
                                QueueItemRow(item = item, castManager = castManager)
                            }
                        }
                    }
                }
            }
        }
    }

    if (castState == CastManager.CastState.CONNECTED) {
        if (showQualityDialog) {
            CastQualityDialog(
                viewModel = viewModel,
                castManager = castManager,
                onDismiss = { showQualityDialog = false },
            )
        }
        if (showPlayerDialog) {
            CastPlayerDialog(
                castManager = castManager,
                onDismiss = { showPlayerDialog = false },
            )
        }
    }
}

/** Scan progress, an empty-result hint and manual entry for networks where discovery finds nothing. */
@Composable
private fun DirectDiscoveryStatus(castManager: CastManager, hasDevices: Boolean) {
    val isScanning by castManager.isScanning.collectAsState()
    var showIpDialog by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when {
            isScanning -> {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Text(
                    text = stringResource(TLMR.strings.cast_searching_devices),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
            }

            !hasDevices -> Text(
                text = stringResource(TLMR.strings.cast_no_devices_found),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )

            else -> Spacer(modifier = Modifier.weight(1f))
        }
        TextButton(onClick = { showIpDialog = true }) {
            Text(stringResource(TLMR.strings.cast_add_device_by_ip))
        }
    }
    if (showIpDialog) {
        AddCastDeviceDialog(castManager = castManager, onDismiss = { showIpDialog = false })
    }
}

@Composable
private fun AddCastDeviceDialog(castManager: CastManager, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var host by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(TLMR.strings.cast_add_device_by_ip)) },
        text = {
            OutlinedTextField(
                value = host,
                onValueChange = { host = it.trim() },
                singleLine = true,
                placeholder = { Text(stringResource(TLMR.strings.cast_device_ip_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
        },
        confirmButton = {
            TextButton(
                enabled = host.isNotBlank() && !checking,
                onClick = {
                    checking = true
                    scope.launch {
                        val found = castManager.addDeviceByIp(host)
                        checking = false
                        if (found) {
                            onDismiss()
                        } else {
                            context.toast(context.stringResource(TLMR.strings.cast_device_not_found, host))
                        }
                    }
                },
            ) {
                Text(stringResource(MR.strings.action_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(MR.strings.action_cancel)) }
        },
    )
}
