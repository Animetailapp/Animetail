package eu.kanade.tachiyomi.ui.player.cast.dlna

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import eu.kanade.presentation.theme.TachiyomiTheme
import eu.kanade.tachiyomi.R
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import mihon.app.di.appGraph

/** The DLNA playback controls, opened when a video starts on the receiver and from its device card. */
class DlnaCastActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val playback = appGraph.dlnaPlayback
        // Disconnecting here, or the receiver dropping the video, ends the session; connecting is not the end.
        playback.state
            .filter { it.renderer == null && it.connecting == null && !it.busy }
            .onEach { finish() }
            .launchIn(lifecycleScope)

        setContent {
            TachiyomiTheme {
                DlnaCastScreen(playback = playback, onMinimize = ::finish)
            }
        }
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
