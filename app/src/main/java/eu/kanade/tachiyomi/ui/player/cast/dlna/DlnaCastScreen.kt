package eu.kanade.tachiyomi.ui.player.cast.dlna

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.cast.components.queue.castQueueSections
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.ArtworkBackdrop
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastQueueSheet
import mihon.app.di.appGraph
import tachiyomi.presentation.core.util.collectAsState as collectPreferenceAsState

/**
 * Full-screen controls of a DLNA receiver: what plays on the TV, its controls and the queue the
 * app keeps for it. Side by side on wide screens, one scrolling column otherwise, like direct cast.
 */
@Composable
internal fun DlnaCastScreen(playback: DlnaPlayback, onMinimize: () -> Unit) {
    val state by playback.state.collectAsState()
    val context = LocalContext.current
    val autoplayNext by remember(context) { context.appGraph.playerPreferences.dlnaAutoplayNext() }
        .collectPreferenceAsState()
    val queue = remember(state.queue) { state.queue.snapshot() }
    val actions = remember(playback) { playback.queueActions() }
    var showQueue by remember { mutableStateOf(false) }
    var showPlayed by rememberSaveable { mutableStateOf(false) }
    val togglePlayed = { showPlayed = !showPlayed }
    val wideLayout = LocalConfiguration.current.screenWidthDp.dp >= WIDE_LAYOUT_MIN_WIDTH
    val nowPlaying: @Composable () -> Unit = {
        DlnaNowPlayingPanel(state, state.nextStartsInSeconds(autoplayNext), playback)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ArtworkBackdrop(imageUrl = state.media?.imageUrl)
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
                DlnaCastTopBar(
                    deviceName = state.renderer?.name.orEmpty(),
                    queueCount = state.queue.upcoming.size,
                    onShowQueue = { showQueue = true },
                    onMinimize = onMinimize,
                    onDisconnect = playback::disconnect,
                )
            },
        ) { padding ->
            Box(modifier = Modifier.padding(padding)) {
                if (wideLayout) {
                    Row {
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            item { nowPlaying() }
                            item { Spacer(Modifier.height(24.dp)) }
                        }
                        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
                            castQueueSections(queue, actions, showPlayed, togglePlayed)
                        }
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        item { nowPlaying() }
                        item { Spacer(Modifier.height(16.dp)) }
                        castQueueSections(queue, actions, showPlayed, togglePlayed)
                    }
                }
            }
        }
    }

    if (showQueue) {
        CastQueueSheet(queue = queue, actions = actions, onDismiss = { showQueue = false })
    }
}

private val WIDE_LAYOUT_MIN_WIDTH = 600.dp
