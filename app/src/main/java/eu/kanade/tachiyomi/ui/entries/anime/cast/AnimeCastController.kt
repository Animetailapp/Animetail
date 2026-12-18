package eu.kanade.tachiyomi.ui.entries.anime.cast

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.entries.anime.components.cast.CastEpisode
import eu.kanade.presentation.entries.anime.components.cast.CastSendState
import eu.kanade.presentation.entries.anime.components.cast.rememberCastSendState
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.cast.CastBackend
import eu.kanade.tachiyomi.ui.player.cast.CastControls
import eu.kanade.tachiyomi.ui.player.cast.canPickCastDevice
import eu.kanade.tachiyomi.ui.player.cast.castWhenConnected
import eu.kanade.tachiyomi.ui.player.cast.components.ConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.components.rememberConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.openCastControls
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
    internal var castEnabled by mutableStateOf(false)
    internal var controls by mutableStateOf(CastControls.MINI_PLAYER)
    internal var tapToCast by mutableStateOf(false)
    internal var alwaysCast by mutableStateOf(false)

    /** The cast sheet with the device list, for either backend. */
    var showDevicePicker by mutableStateOf(false)
        private set

    private var actionAwaitingDevice: (() -> Unit)? = null

    // Google Cast's own dialog, if the user turned off the cast sheet for it.
    private val usesGooglePicker
        get() = castManager.backend != CastBackend.DIRECT &&
            !context.appGraph.playerPreferences.googleCastCustomPicker().get()

    val isConnected get() = connected != ConnectedCast.NONE

    val showsButton get() = castEnabled

    val showsMiniPlayer get() = castEnabled && isConnected && controls == CastControls.MINI_PLAYER

    val canSendEpisodes get() = castEnabled

    /** Whether a tapped episode goes to a cast device instead of the player, connecting to one if needed. */
    val castsTappedEpisodes get() = castEnabled && (alwaysCast || (tapToCast && isConnected))

    fun onCastButtonClicked() {
        when (connected) {
            ConnectedCast.NONE -> if (usesGooglePicker) castWhenConnected(context) {} else showDevicePicker = true
            ConnectedCast.GOOGLE_CAST -> openCastControls(context, direct = false)
            ConnectedCast.DIRECT -> openCastControls(context, direct = true)
        }
    }

    fun dismissDevicePicker() {
        showDevicePicker = false
        actionAwaitingDevice = null
    }

    /** Sends [episodes], asking play now or queue even when a choice was saved if [ask]. */
    fun send(anime: Anime, episodes: List<Episode>, ask: Boolean = false) =
        send(episodes.map { CastEpisode(anime, it) }, ask)

    /**
     * Sends [episodes], which may belong to different anime, connecting to a device first if needed.
     *
     * @param onDispatched runs once the episodes are actually sent, not when the device picker,
     * the cast sheet or Google's own, is dismissed.
     */
    fun send(episodes: List<CastEpisode>, ask: Boolean = false, onDispatched: () -> Unit = {}) {
        when {
            isConnected -> sendState.send(episodes, ask = ask, onDispatched = onDispatched)

            usesGooglePicker -> castWhenConnected(context) {
                sendState.send(episodes, ask = ask, onDispatched = onDispatched)
            }

            else -> {
                actionAwaitingDevice = { sendState.send(episodes, ask = ask, onDispatched = onDispatched) }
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

    private val isConnectedToCurrentBackend: Boolean
        get() = if (castManager.backend == CastBackend.DIRECT) {
            connected == ConnectedCast.DIRECT
        } else {
            connected == ConnectedCast.GOOGLE_CAST
        }

    internal fun onConnectionChanged() {
        if (!isConnectedToCurrentBackend) return
        val action = actionAwaitingDevice
        dismissDevicePicker()
        action?.invoke()
    }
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
    LaunchedEffect(controller.connected) { controller.onConnectionChanged() }
    controller.castEnabled = preferences.enableCast().collectAsState().value
    controller.controls = preferences.castControls().collectAsState().value
    controller.tapToCast = preferences.castTappedEpisodes().collectAsState().value
    controller.alwaysCast = preferences.alwaysPlayOnCast().collectAsState().value
    return controller
}
