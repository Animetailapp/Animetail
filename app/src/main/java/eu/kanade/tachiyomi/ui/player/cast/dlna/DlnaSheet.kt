package eu.kanade.tachiyomi.ui.player.cast.dlna

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import eu.kanade.presentation.theme.TachiyomiTheme
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.CastDeviceCard
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.CastDeviceStatus
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.CastSearchingIndicator
import kotlinx.coroutines.CancellationException
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun DlnaSheet(viewModel: PlayerViewModel, onDismissRequest: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val playback = viewModel.dlnaPlayback
    val state by playback.state.collectAsState()
    val video by viewModel.currentVideo.collectAsState()
    val activeRenderer = state.renderer
    var search by remember { mutableIntStateOf(0) }
    var searching by remember { mutableStateOf(true) }
    var discoveryFailed by remember { mutableStateOf(false) }
    var devices by remember { mutableStateOf(emptyList<DlnaRenderer>()) }

    LaunchedEffect(search, activeRenderer) {
        if (activeRenderer != null) return@LaunchedEffect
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

    ModalBottomSheet(onDismissRequest = onDismissRequest) {
        TachiyomiTheme {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(TLMR.strings.cast_dlna_devices), style = MaterialTheme.typography.titleLarge)
                if (state.failed || discoveryFailed) {
                    Text(stringResource(TLMR.strings.cast_dlna_error), color = MaterialTheme.colorScheme.error)
                }
                if (activeRenderer != null) {
                    Text(stringResource(TLMR.strings.cast_playing_on, activeRenderer.name))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = playback::play, enabled = !state.busy) {
                            Text(stringResource(TLMR.strings.cast_play))
                        }
                        TextButton(onClick = playback::pause, enabled = !state.busy) {
                            Text(stringResource(TLMR.strings.cast_pause))
                        }
                        TextButton(onClick = playback::stop, enabled = !state.busy) {
                            Text(stringResource(TLMR.strings.cast_stop_video))
                        }
                    }
                } else {
                    val playable = video?.takeIf { it.usesHttpServer() || it.videoUrl.startsWith("http") }
                    if (playable == null) Text(stringResource(TLMR.strings.cast_dlna_video_unavailable))
                    if (searching) {
                        CastSearchingIndicator()
                    } else {
                        if (devices.isEmpty() && !discoveryFailed) {
                            Text(stringResource(TLMR.strings.cast_dlna_no_devices))
                        }
                        devices.forEach { renderer ->
                            if (playable == null || state.busy) {
                                Text(renderer.name)
                            } else {
                                CastDeviceCard(
                                    name = renderer.name,
                                    status = CastDeviceStatus.AVAILABLE,
                                    onClick = {
                                        playback.send(
                                            renderer,
                                            playable,
                                            viewModel.currentSource.value as? AnimeHttpSource,
                                            onPlaying = viewModel::pause,
                                        )
                                    },
                                )
                            }
                        }
                        TextButton(onClick = { search++ }, enabled = !state.busy) {
                            Text(stringResource(TLMR.strings.cast_search_again))
                        }
                    }
                }
                TextButton(onClick = onBack, enabled = !state.busy) {
                    Text(stringResource(TLMR.strings.cast_dlna_back))
                }
            }
        }
    }
}
