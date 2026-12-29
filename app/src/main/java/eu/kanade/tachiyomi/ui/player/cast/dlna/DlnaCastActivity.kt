package eu.kanade.tachiyomi.ui.player.cast.dlna

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import eu.kanade.presentation.theme.TachiyomiTheme
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.cast.components.CastSheet
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import mihon.app.di.appGraph

/** The DLNA playback controls, opened when a video starts on the receiver and from its device card. */
class DlnaCastActivity : ComponentActivity() {

    // Only to pick another device.
    private val castManagerDelegate = lazy { CastManager(this, appGraph.preferenceStore) }
    private val castManager by castManagerDelegate

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val playback = appGraph.dlnaPlayback
        // Only the user ends it for good; a renderer that went away or is connecting is not the end.
        playback.state
            .filter { it.renderer == null && it.connecting == null && it.lostRenderer == null && !it.busy }
            .onEach { finish() }
            .launchIn(lifecycleScope)

        setContent {
            TachiyomiTheme {
                var showDevicePicker by remember { mutableStateOf(false) }
                DlnaCastScreen(
                    playback = playback,
                    onMinimize = ::finish,
                    onPickDevice = { showDevicePicker = true },
                )
                if (showDevicePicker) {
                    val state by playback.state.collectAsState()
                    LaunchedEffect(state.renderer) { if (state.renderer != null) showDevicePicker = false }
                    CastSheet(castManager, viewModel = null, onDismissRequest = { showDevicePicker = false })
                }
            }
        }
    }

    override fun onDestroy() {
        if (castManagerDelegate.isInitialized()) castManager.cleanup()
        super.onDestroy()
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.fade_in, R.anim.slide_out_down)
    }
}

internal fun openDlnaControls(context: Context) {
    val intent = Intent(context, DlnaCastActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
    if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
    @Suppress("DEPRECATION")
    (context as? Activity)?.overridePendingTransition(R.anim.slide_in_up, R.anim.player_fade_out)
}
