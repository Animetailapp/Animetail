package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastController
import eu.kanade.tachiyomi.ui.player.cast.relativeSeekTarget
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import logcat.LogPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.util.collectAsState as collectPreferenceAsState

/** Commands of the direct cast controls; the screen only lays them out. */
@Stable
class DirectCastControls internal constructor(
    private val controller: DirectCastController,
    private val scope: CoroutineScope,
    private val onCommandFailed: () -> Unit,
    private val state: State<DirectCastUiState>,
) {
    val uiState: DirectCastUiState get() = state.value

    fun togglePlayPause() = command {
        if (uiState.isDisconnected) return@command controller.reconnect()
        val session = controller.session.value ?: return@command
        when {
            uiState.status == CastPlaybackStatus.STOPPED -> controller.resumeStopped()

            uiState.status == CastPlaybackStatus.FINISHED || uiState.status == CastPlaybackStatus.FAILED ->
                controller.replayCurrent()

            uiState.isPlaying -> session.pause()

            else -> session.play()
        }
    }

    fun seekTo(positionSeconds: Double) = command { controller.session.value?.seek(positionSeconds) }

    fun seekBy(offsetSeconds: Int) {
        val targetMs = relativeSeekTarget(
            positionMs = (uiState.positionSeconds * 1000).toLong(),
            offsetMs = offsetSeconds * 1000L,
            durationMs = (uiState.durationSeconds * 1000).toLong(),
        )
        seekTo(targetMs / 1000.0)
    }

    fun skipToNext() = command { controller.skipToNext() }

    fun skipToPrevious() = command { controller.skipToPrevious() }

    fun setPlaybackSpeed(speed: Float) = command { controller.setPlaybackSpeed(speed) }

    fun setVolume(volume: Float) = command { controller.session.value?.setVolume(volume.toDouble()) }

    fun setMuted(muted: Boolean) = command { controller.session.value?.setMuted(muted) }

    fun playFromQueue(itemId: Int) = command { controller.jumpTo(itemId) }

    fun removeFromQueue(itemId: Int) = controller.removeFromQueue(itemId)

    /** Moves a queued video to [index] of the whole queue. */
    fun moveInQueue(itemId: Int, index: Int) = controller.moveInQueue(itemId, index)

    fun requeue(itemId: Int) = controller.requeue(itemId)

    fun restoreToQueue(itemId: Int) = controller.restoreToQueue(itemId)

    fun forget(itemId: Int) = controller.forget(itemId)

    fun playRemoved(itemId: Int) = command { controller.playRemoved(itemId) }

    /** Stops the video and closes the media app on the TV. */
    fun stopVideo() = command { controller.stopVideo() }

    /** Closes the media app on the TV and ends the session, like Google Cast's disconnect, or gives up a lost one. */
    fun disconnect() = controller.endSession()

    fun reconnect() = controller.reconnect()

    private fun command(block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logcat(LogPriority.WARN, e) { "Direct cast command failed" }
                onCommandFailed()
            }
        }
    }
}

/** The direct cast session's controls, refreshed twice a second while playing. */
@Composable
fun rememberDirectCastControls(): DirectCastControls {
    val context = LocalContext.current
    val graph = remember(context) { context.appGraph }
    val controller = graph.directCastController
    val preferences = graph.playerPreferences
    val scope = rememberCoroutineScope()

    val state = controller.state.collectAsState()
    val queue = controller.queue.collectAsState()
    val device = controller.device.collectAsState()
    val speed = preferences.castPlaybackSpeed().collectPreferenceAsState()
    val autoplay = preferences.castQueueAutoplay().collectPreferenceAsState()
    val stoppedAt = controller.stoppedAtSeconds.collectAsState()
    val interrupted = controller.interrupted.collectAsState()
    val retrying = controller.isRetrying.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    fun currentUiState() = DirectCastUiState.from(
        state.value,
        queue.value,
        device.value,
        speed.value,
        autoplay.value,
        System.currentTimeMillis(),
        stoppedAt.value,
        interrupted.value,
        retrying.value,
    )
    val uiState = produceState(
        initialValue = currentUiState(),
        state.value,
        queue.value,
        device.value,
        speed.value,
        autoplay.value,
        stoppedAt.value,
        interrupted.value,
        retrying.value,
    ) {
        value = currentUiState()
        // Statuses redraw the screen on their own; the clock only moves while the video plays,
        // and nobody sees it while the screen is hidden.
        if (!value.isPlaying) return@produceState
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = currentUiState()
                delay(TICK_MS)
            }
        }
    }
    return remember(controller, scope) {
        DirectCastControls(
            controller = controller,
            scope = scope,
            onCommandFailed = { context.toast(TLMR.strings.cast_command_failed) },
            state = uiState,
        )
    }
}

private const val TICK_MS = 1_000L
