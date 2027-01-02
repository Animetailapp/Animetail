package eu.kanade.tachiyomi.ui.player.cast.dlna

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import eu.kanade.tachiyomi.ui.player.cast.CastEpisodeInfo
import eu.kanade.tachiyomi.ui.player.cast.CastEpisodeInfoReader
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.CastDeviceStatus
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.castDeviceType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import mihon.app.di.appGraph
import okhttp3.HttpUrl
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import java.io.IOException

/** DLNA receivers found on the network for a cast device sheet, and how to send the current episode to them. */
internal class DlnaPicker(
    val state: DlnaPlayback.State,
    val devices: List<DlnaRenderer>,
    val searching: Boolean,
    val discoveryFailed: Boolean,
    val searchAgain: () -> Unit,
    val send: (DlnaRenderer) -> Unit,
    /** Ends the session, cancelling a receiver still connecting. */
    val disconnect: () -> Unit,
    /** Stops connecting to a receiver, keeping a lost video waiting for one. */
    val cancelConnecting: () -> Unit,
    /** Whether picking a receiver opens the controls, which show the video loading. */
    val showsControlsOnPick: Boolean,
    /** Whether a cast device is connecting, which keeps the receivers from being picked meanwhile. */
    val castConnecting: Boolean,
) {
    val isEmpty get() = devices.isEmpty() && state.renderer == null

    /** Whether a receiver is connecting or loading a video, which keeps cast devices from being picked. */
    val isConnecting get() = state.busy || state.connecting != null

    /** Ends the DLNA session before a cast device takes over: only one device plays at a time. */
    fun releaseForCast() {
        if (state.renderer != null || state.connecting != null) disconnect()
    }
}

/**
 * Null when DLNA casting is turned off. From the player, picking a receiver sends the current video;
 * without one, as on the anime screen, it only selects the receiver for the episodes sent next.
 * Picking a receiver ends the [castManager] session first, so a cast device and a receiver never
 * play at once.
 */
@Composable
internal fun rememberDlnaPicker(viewModel: PlayerViewModel?, castManager: CastManager): DlnaPicker? {
    val context = LocalContext.current
    if (!remember(context) { context.appGraph.playerPreferences.enableDlnaCast().get() }) return null

    val playback = remember(context) { context.appGraph.dlnaPlayback }
    val state by playback.state.collectAsState()
    val castState by castManager.castState.collectAsState()
    var search by remember { mutableIntStateOf(0) }
    var devices by remember { mutableStateOf(emptyList<DlnaRenderer>()) }
    var searching by remember { mutableStateOf(true) }
    var discoveryFailed by remember { mutableStateOf(false) }

    LaunchedEffect(search) {
        while (true) {
            searching = true
            try {
                devices = DlnaClient.discover(context.applicationContext)
                discoveryFailed = false
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                discoveryFailed = true
            } finally {
                searching = false
            }
            delay(DISCOVERY_REFRESH_INTERVAL_MS)
        }
    }

    // Read ahead because picking a receiver can't wait: the anime the player loaded misses later edits.
    val currentEpisodeInfo by produceState<CastEpisodeInfo?>(null, viewModel) {
        viewModel ?: return@produceState
        val reader = CastEpisodeInfoReader(context)
        combine(viewModel.currentAnime, viewModel.currentEpisode, ::Pair).collectLatest { (anime, episode) ->
            value = reader.read(anime, episode?.id, episode?.name.orEmpty(), viewModel.currentSource.value)
        }
    }

    return DlnaPicker(
        state = state,
        devices = devices,
        // The periodic refresh keeps the list current without showing the sheet as searching again.
        searching = searching && devices.isEmpty(),
        discoveryFailed = discoveryFailed,
        searchAgain = { search++ },
        showsControlsOnPick = viewModel != null,
        castConnecting = castState == CastManager.CastState.CONNECTING,
        disconnect = playback::disconnect,
        cancelConnecting = playback::cancelConnecting,
        send = send@{ renderer ->
            if (castState != CastManager.CastState.DISCONNECTED) castManager.endSession()
            if (viewModel == null) {
                playback.select(renderer)
                return@send
            }
            val anime = viewModel.currentAnime.value
            val episode = viewModel.currentEpisode.value
            val episodeInfo = currentEpisodeInfo?.takeIf { it.episodeId == episode?.id }
            playback.send(
                renderer = renderer,
                item = DlnaQueueItem(
                    media = episodeInfo?.let(DlnaMedia::of) ?: DlnaMedia(
                        title = anime?.title.orEmpty(),
                        subtitle = episode?.name.orEmpty(),
                        imageUrl = anime?.thumbnailUrl,
                    ),
                    episodeId = episode?.id,
                    sourceId = anime?.source,
                ),
                startSeconds = viewModel.pos.value.toDouble(),
                getVideo = {
                    withTimeoutOrNull(VIDEO_RESOLVE_TIMEOUT_MS) { viewModel.currentVideo.filterNotNull().first() }
                },
                source = { viewModel.currentSource.value as? AnimeHttpSource },
                onPlaying = viewModel::pause,
            )
        },
    )
}

/**
 * The DLNA cards of a cast device sheet: the connected receiver first, then the others. [card] draws
 * each one in the sheet's own style. In the player [onPicked] closes the sheet once a tapped receiver
 * plays, so a failure stays visible in the sheet.
 */
@Composable
internal fun DlnaDevices(
    picker: DlnaPicker,
    onPicked: () -> Unit,
    card: @Composable (
        name: String,
        type: String,
        status: CastDeviceStatus,
        enabled: Boolean,
        onClick: () -> Unit,
    ) -> Unit,
) {
    val context = LocalContext.current
    var picked by remember { mutableStateOf<HttpUrl?>(null) }
    LaunchedEffect(picker.state, picked) {
        val target = picked ?: return@LaunchedEffect
        val state = picker.state
        if (state.busy || state.connecting != null) return@LaunchedEffect
        picked = null
        if (state.renderer?.endpoint != target || state.failed || state.videoUnavailable) return@LaunchedEffect
        onPicked()
        if (picker.showsControlsOnPick) openDlnaControls(context)
    }
    if (picker.discoveryFailed || picker.state.failed) {
        Text(stringResource(TLMR.strings.cast_dlna_error), color = MaterialTheme.colorScheme.error)
    }
    if (picker.state.videoUnavailable) {
        Text(stringResource(TLMR.strings.cast_dlna_video_unavailable), style = MaterialTheme.typography.bodySmall)
    }
    val connected = picker.state.renderer
    if (connected != null) {
        val loading = picker.state.connecting?.endpoint == connected.endpoint
        val status = if (loading) CastDeviceStatus.CONNECTING else CastDeviceStatus.CONNECTED
        card(connected.name, connected.type(), status, true) {
            onPicked()
            openDlnaControls(context)
        }
    }
    picker.devices.filterNot { it.endpoint == connected?.endpoint }.forEach { renderer ->
        val status = if (renderer.endpoint == picker.state.connecting?.endpoint) {
            CastDeviceStatus.CONNECTING
        } else {
            CastDeviceStatus.AVAILABLE
        }
        val connecting = status == CastDeviceStatus.CONNECTING
        card(renderer.name, renderer.type(), status, connecting || !(picker.state.busy || picker.castConnecting)) {
            if (connecting) {
                picked = null
                picker.cancelConnecting()
                return@card
            }
            // Elsewhere the screen sending the episode closes the sheet once the TV plays it.
            if (picker.showsControlsOnPick) picked = renderer.endpoint
            picker.send(renderer)
        }
    }
}

/** Receivers a sheet can still connect to, for its "N devices available" header. */
internal val DlnaPicker?.availableCount get() =
    this?.devices.orEmpty().count { it.endpoint != this?.state?.renderer?.endpoint }

@Composable
private fun DlnaRenderer.type() = castDeviceType(name, model, manufacturer, dlna = true)

private const val DISCOVERY_REFRESH_INTERVAL_MS = 20_000L
private const val VIDEO_RESOLVE_TIMEOUT_MS = 10_000L
