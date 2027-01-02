package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Full-screen controls of the direct cast session: what plays on the TV, its controls and the
 * queue. Side by side on wide screens, one scrolling column otherwise.
 */
@Composable
fun DirectCastScreen(
    controls: DirectCastControls,
    onMinimize: () -> Unit,
    onSubtitleSettings: () -> Unit,
    onPickDevice: () -> Unit,
) {
    val state = controls.uiState
    var showQueue by remember { mutableStateOf(false) }
    var showPlayed by rememberSaveable { mutableStateOf(false) }
    val togglePlayed = { showPlayed = !showPlayed }
    val wideLayout = LocalConfiguration.current.screenWidthDp.dp >= WIDE_LAYOUT_MIN_WIDTH

    Box(modifier = Modifier.fillMaxSize()) {
        ArtworkBackdrop(imageUrl = state.imageUrl)
        Scaffold(
            containerColor = Color.Transparent,
            // A transparent container gets no content color of its own, which left the text black.
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
                DirectCastTopBar(
                    deviceName = state.deviceName,
                    queueCount = state.upcoming.size,
                    onShowQueue = { showQueue = true },
                    onMinimize = onMinimize,
                    onSubtitleSettings = onSubtitleSettings,
                    onDisconnect = controls::disconnect,
                    disconnected = state.isDisconnected,
                )
            },
        ) { padding ->
            Box(modifier = Modifier.padding(padding)) {
                if (wideLayout) {
                    Row {
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            lostDevice(controls, onPickDevice)
                            item { NowPlayingPanel(controls, onStopVideo = controls::stopVideo) }
                            item { Spacer(Modifier.height(24.dp)) }
                        }
                        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
                            castQueue(controls, showPlayed, togglePlayed)
                        }
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        lostDevice(controls, onPickDevice)
                        item { NowPlayingPanel(controls, onStopVideo = controls::stopVideo) }
                        item { Spacer(Modifier.height(16.dp)) }
                        castQueue(controls, showPlayed, togglePlayed)
                    }
                }
            }
        }
    }

    if (showQueue) {
        CastQueueSheet(queue = state.queue, actions = controls.queueActions(), onDismiss = { showQueue = false })
    }
}

private fun LazyListScope.lostDevice(controls: DirectCastControls, onPickDevice: () -> Unit) {
    if (!controls.uiState.isDisconnected) return
    item {
        LostDeviceCard(
            deviceName = controls.uiState.deviceName,
            onReconnect = controls::reconnect,
            onSecondaryAction = onPickDevice,
            secondaryAction = stringResource(TLMR.strings.cast_pick_other_device),
            modifier = Modifier.padding(horizontal = 24.dp),
        )
    }
}

private val WIDE_LAYOUT_MIN_WIDTH = 600.dp
