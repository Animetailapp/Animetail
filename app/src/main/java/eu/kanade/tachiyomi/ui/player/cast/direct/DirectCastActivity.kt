package eu.kanade.tachiyomi.ui.player.cast.direct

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
import eu.kanade.tachiyomi.ui.player.cast.components.SubtitleSettingsDialog
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.DirectCastScreen
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.rememberDirectCastControls
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import mihon.app.di.appGraph

/** The direct cast controls, opened when a video starts on the TV and from the mini player or bubble. */
class DirectCastActivity : ComponentActivity() {

    // For the subtitle style, which it maps to the receiver's text track style, and for picking another device.
    private val castManager by lazy { CastManager(this, appGraph.preferenceStore) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Only the user ends it for good; a session lost some other way stays here to be picked up again.
        val controller = appGraph.directCastController
        combine(controller.session, controller.interrupted) { session, interrupted -> session ?: interrupted }
            .filter { it == null }
            .onEach { finish() }
            .launchIn(lifecycleScope)

        setContent {
            TachiyomiTheme {
                var showSubtitleSettings by remember { mutableStateOf(false) }
                var showDevicePicker by remember { mutableStateOf(false) }
                DirectCastScreen(
                    controls = rememberDirectCastControls(),
                    onMinimize = ::finish,
                    onSubtitleSettings = { showSubtitleSettings = true },
                    onPickDevice = { showDevicePicker = true },
                )
                if (showDevicePicker) {
                    val interrupted by controller.interrupted.collectAsState()
                    LaunchedEffect(interrupted) { if (interrupted == null) showDevicePicker = false }
                    CastSheet(castManager, viewModel = null, onDismissRequest = { showDevicePicker = false })
                }
                if (showSubtitleSettings) {
                    SubtitleSettingsDialog(
                        onDismissRequest = { showSubtitleSettings = false },
                        initialSettings = remember { castManager.getDefaultSubtitleSettings() },
                        onSettingsChanged = castManager::applySubtitleSettings,
                    )
                }
            }
        }
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.fade_in, R.anim.slide_out_down)
    }

    companion object {
        fun open(context: Context) {
            val intent = Intent(context, DirectCastActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            @Suppress("DEPRECATION")
            (context as? Activity)?.overridePendingTransition(R.anim.slide_in_up, R.anim.player_fade_out)
        }
    }
}
