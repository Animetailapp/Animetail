package eu.kanade.tachiyomi.ui.player.cast.dlna

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.castDeviceType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

internal data class DlnaPicker(
    val playback: DlnaPlayback,
    val state: DlnaPlayback.State,
    val devices: List<DlnaRenderer>,
    val searching: Boolean,
    val failed: Boolean,
    val searchAgain: () -> Unit,
    val send: (DlnaRenderer) -> Unit,
)

@Composable
internal fun rememberDlnaPicker(viewModel: PlayerViewModel?): DlnaPicker? {
    if (viewModel == null || !viewModel.playerPreferences.enableDlnaCast().get()) return null

    val context = LocalContext.current.applicationContext
    val playback = viewModel.dlnaPlayback
    val state by playback.state.collectAsState()
    var search by remember { mutableIntStateOf(0) }
    var searching by remember { mutableStateOf(true) }
    var discoveryFailed by remember { mutableStateOf(false) }
    var devices by remember { mutableStateOf(emptyList<DlnaRenderer>()) }

    LaunchedEffect(search) {
        searching = true
        discoveryFailed = false
        try {
            devices = DlnaClient.discover(context)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            devices = emptyList()
            discoveryFailed = true
        } finally {
            searching = false
        }
    }

    return DlnaPicker(
        playback = playback,
        state = state,
        devices = devices.filterNot { it.endpoint == state.renderer?.endpoint },
        searching = searching,
        failed = discoveryFailed || state.failed,
        searchAgain = { search++ },
        send = { renderer ->
            playback.send(
                renderer,
                getVideo = { withTimeoutOrNull(10_000) { viewModel.currentVideo.filterNotNull().first() } },
                source = { viewModel.currentSource.value as? AnimeHttpSource },
                onPlaying = viewModel::pause,
            )
        },
    )
}

@Composable
internal fun DlnaPickerStatus(picker: DlnaPicker) {
    if (picker.failed) {
        Text(stringResource(TLMR.strings.cast_dlna_error), color = MaterialTheme.colorScheme.error)
    }
    if (picker.state.videoUnavailable) {
        Text(stringResource(TLMR.strings.cast_dlna_video_unavailable), style = MaterialTheme.typography.bodySmall)
    }
    val renderer = picker.state.renderer ?: return
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(renderer.name, style = MaterialTheme.typography.titleMedium)
            Text(
                castDeviceType(renderer.name, renderer.model, renderer.manufacturer, dlna = true),
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = picker.playback::play, enabled = !picker.state.busy) {
                    Text(stringResource(TLMR.strings.cast_play))
                }
                TextButton(onClick = picker.playback::pause, enabled = !picker.state.busy) {
                    Text(stringResource(TLMR.strings.cast_pause))
                }
                TextButton(onClick = picker.playback::stop, enabled = !picker.state.busy) {
                    Text(stringResource(TLMR.strings.cast_stop_video))
                }
            }
        }
    }
}
