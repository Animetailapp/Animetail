package eu.kanade.tachiyomi.ui.entries.anime.cast

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.entries.anime.components.cast.CastEpisode
import eu.kanade.presentation.entries.anime.components.cast.CastSendState
import eu.kanade.presentation.entries.anime.components.cast.rememberCastSendState
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.cast.CastBackend
import eu.kanade.tachiyomi.ui.player.cast.CastControls
import eu.kanade.tachiyomi.ui.player.cast.LostCast
import eu.kanade.tachiyomi.ui.player.cast.canPickCastDevice
import eu.kanade.tachiyomi.ui.player.cast.castWhenConnected
import eu.kanade.tachiyomi.ui.player.cast.components.ConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.components.rememberConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.dlna.openDlnaControls
import eu.kanade.tachiyomi.ui.player.cast.openCastControls
import eu.kanade.tachiyomi.ui.player.cast.openControls
import eu.kanade.tachiyomi.ui.player.cast.rememberLostCast
import mihon.app.di.appGraph
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.presentation.core.util.collectAsState

/** Cast controls of the anime screen: its top bar button, mini player and episode sending. */
@Stable
class AnimeCastController internal constructor(
    private val context: Context,
    val castManager: CastManager,
    val sendState: CastSendState,
) {
    internal var connected by mutableStateOf(ConnectedCast.NONE)
    internal var lostCast by mutableStateOf<LostCast?>(null)
    internal var castEnabled by mutableStateOf(false)
    internal var controls by mutableStateOf(CastControls.MINI_PLAYER)
    internal var tapToCast by mutableStateOf(false)
    internal var alwaysCast by mutableStateOf(false)

    /** The cast sheet with the device list, for either backend. */
    var showDevicePicker by mutableStateOf(false)
        private set

    private var actionAwaitingDevice: (() -> Unit)? = null

    // Google Cast's own dialog, if the user turned off the cast sheet for it. It can't list DLNA receivers.
    private val usesGooglePicker
        get() = castManager.backend != CastBackend.DIRECT &&
            !context.appGraph.playerPreferences.googleCastCustomPicker().get() &&
            !context.appGraph.playerPreferences.enableDlnaCast().get()

    val isConnected get() = connected != ConnectedCast.NONE

    val showsButton get() = castEnabled

    val showsMiniPlayer get() = castEnabled && (isConnected || lostCast != null) && controls == CastControls.MINI_PLAYER

    val canSendEpisodes get() = castEnabled

    /** Whether a tapped episode goes to a cast device instead of the player, connecting to one if needed. */
    val castsTappedEpisodes get() = castEnabled && (alwaysCast || (tapToCast && isConnected))

    fun onCastButtonClicked() {
        lostCast?.let { return it.openControls(context) }
        when (connected) {
            ConnectedCast.NONE -> if (usesGooglePicker) castWhenConnected(context) {} else showDevicePicker = true
            ConnectedCast.GOOGLE_CAST -> openCastControls(context, direct = false)
            ConnectedCast.DIRECT -> openCastControls(context, direct = true)
            ConnectedCast.DLNA -> openDlnaControls(context)
        }
    }

    fun dismissDevicePicker() {
        showDevicePicker = false
        actionAwaitingDevice = null
        dlnaLoad = DlnaLoad.NONE
    }

    /** Sends [episode] with [video], which the user picked for it. */
    fun send(anime: Anime, episode: Episode, video: Video, onDispatched: () -> Unit) =
        send(listOf(CastEpisode(anime, episode)), video = video, onDispatched = onDispatched)

    /** Sends [episodes], asking play now or queue even when a choice was saved if [ask]. */
    fun send(anime: Anime, episodes: List<Episode>, ask: Boolean = false) =
        send(episodes.map { CastEpisode(anime, it) }, ask = ask)

    /**
     * Sends [episodes], which may belong to different anime, connecting to a device first if needed.
     *
     * @param video the one to send of a single episode, or null to look for the best one.
     * @param onDispatched runs once the episodes are actually sent, not when the device picker,
     * the cast sheet or Google's own, is dismissed.
     */
    fun send(
        episodes: List<CastEpisode>,
        video: Video? = null,
        ask: Boolean = false,
        toQueue: Boolean = false,
        onDispatched: () -> Unit = {},
    ) {
        val sendAll = { sendState.send(episodes, video, ask, toQueue, onDispatched) }
        when {
            isConnected -> sendAll()

            usesGooglePicker -> castWhenConnected(context) { sendAll() }

            else -> {
                actionAwaitingDevice = sendAll
                showDevicePicker = true
            }
        }
    }

    internal fun whenConnected(action: () -> Unit) {
        when {
            isConnectedToCurrentBackend -> action()

            usesGooglePicker && canPickCastDevice(context) -> castWhenConnected(context) { action() }

            else -> {
                actionAwaitingDevice = action
                showDevicePicker = true
            }
        }
    }

    // A DLNA receiver is picked in the same sheet as either cast backend.
    private val isConnectedToCurrentBackend: Boolean
        get() = connected == ConnectedCast.DLNA || if (castManager.backend == CastBackend.DIRECT) {
            connected == ConnectedCast.DIRECT
        } else {
            connected == ConnectedCast.GOOGLE_CAST
        }

    internal fun onConnectionChanged() {
        if (!isConnectedToCurrentBackend) return
        val action = actionAwaitingDevice
        if (connected == ConnectedCast.DLNA && action != null) {
            // DLNA connects in no time but loads the episode for seconds: the sheet shows that, and
            // a failure, until the TV plays it.
            actionAwaitingDevice = null
            dlnaLoad = DlnaLoad.AWAITED
            action()
            return
        }
        dismissDevicePicker()
        action?.invoke()
    }

    internal fun onDlnaLoadingChanged(loading: Boolean) {
        dlnaLoad = when {
            dlnaLoad == DlnaLoad.AWAITED && loading -> DlnaLoad.RUNNING

            dlnaLoad == DlnaLoad.RUNNING && !loading -> {
                if (context.appGraph.dlnaPlayback.lastSendSucceeded) dismissDevicePicker()
                DlnaLoad.NONE
            }

            else -> dlnaLoad
        }
    }

    private var dlnaLoad = DlnaLoad.NONE

    private enum class DlnaLoad { NONE, AWAITED, RUNNING }
}

@Composable
fun rememberAnimeCastController(): AnimeCastController {
    val context = LocalContext.current
    val graph = remember(context) { context.appGraph }
    val sendState = rememberCastSendState()
    val castManager = remember(context) { CastManager(context as ComponentActivity, graph.preferenceStore) }
    DisposableEffect(castManager) {
        castManager.reconnect()
        onDispose { castManager.cleanup() }
    }
    val controller = remember(castManager, sendState) { AnimeCastController(context, castManager, sendState) }
    val preferences = graph.playerPreferences
    controller.connected = rememberConnectedCast()
    controller.lostCast = rememberLostCast()
    LaunchedEffect(controller.connected) { controller.onConnectionChanged() }
    val dlnaState by graph.dlnaPlayback.state.collectAsState()
    val dlnaLoading = dlnaState.busy || dlnaState.connecting != null
    LaunchedEffect(dlnaLoading) { controller.onDlnaLoadingChanged(dlnaLoading) }
    controller.castEnabled = preferences.enableCast().collectAsState().value
    controller.controls = preferences.castControls().collectAsState().value
    controller.tapToCast = preferences.castTappedEpisodes().collectAsState().value
    controller.alwaysCast = preferences.alwaysPlayOnCast().collectAsState().value
    return controller
}
