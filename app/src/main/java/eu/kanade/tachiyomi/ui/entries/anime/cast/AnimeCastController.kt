package eu.kanade.tachiyomi.ui.entries.anime.cast

import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.entries.anime.components.cast.CastSendState
import eu.kanade.presentation.entries.anime.components.cast.rememberCastSendState
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.cast.CastBackend
import eu.kanade.tachiyomi.ui.player.cast.CastControls
import eu.kanade.tachiyomi.ui.player.cast.ExpandedControlsActivity
import eu.kanade.tachiyomi.ui.player.cast.castWhenConnected
import eu.kanade.tachiyomi.ui.player.cast.components.ConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.components.rememberConnectedCast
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

    var showDirectControls by mutableStateOf(false)
        private set

    // The direct backend connects from the player's cast sheet, so it has nothing to do here until then.
    private val connectsHere get() = castManager.backend == CastBackend.GOOGLE_CAST

    val isConnected get() = connected != ConnectedCast.NONE

    val showsButton get() = castEnabled && (isConnected || connectsHere)

    val showsMiniPlayer get() = castEnabled && isConnected && controls == CastControls.MINI_PLAYER

    val canSendEpisodes get() = castEnabled && (isConnected || connectsHere)

    /** Whether a tapped episode goes to the cast device instead of the player. */
    val castsTappedEpisodes get() = castEnabled && tapToCast && isConnected

    fun onCastButtonClicked() {
        when (connected) {
            ConnectedCast.NONE -> castWhenConnected(context) {}
            ConnectedCast.GOOGLE_CAST -> context.startActivity(Intent(context, ExpandedControlsActivity::class.java))
            ConnectedCast.DIRECT -> showDirectControls = true
        }
    }

    fun dismissDirectControls() {
        showDirectControls = false
    }

    /** Sends [episodes], asking play now or queue even when a choice was saved if [ask]. */
    fun send(anime: Anime, episodes: List<Episode>, ask: Boolean = false) {
        sendState.send(anime, episodes, ask = ask)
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
    controller.castEnabled = preferences.enableCast().collectAsState().value
    controller.controls = preferences.castControls().collectAsState().value
    controller.tapToCast = preferences.castTappedEpisodes().collectAsState().value
    return controller
}
