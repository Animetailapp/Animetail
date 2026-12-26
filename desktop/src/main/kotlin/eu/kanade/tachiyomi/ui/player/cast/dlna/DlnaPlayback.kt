package eu.kanade.tachiyomi.ui.player.cast.dlna

import com.animetail.desktop.player.DlnaRenderer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Pure JVM DLNA playback state holder matching Android's `DlnaPlayback`.
 */
class DlnaPlayback {
    data class State(
        val renderer: DlnaRenderer? = null,
        val media: DlnaMedia? = null,
        val transportState: String = "NO_MEDIA_PRESENT",
        val positionSeconds: Double = 0.0,
        val durationSeconds: Double = 0.0,
        val positionReadAtMs: Long = 0L,
        val busy: Boolean = false,
        val queue: DlnaQueue = DlnaQueue(),
    ) {
        val isPlaying: Boolean get() = transportState == "PLAYING"
    }

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    fun setRenderer(renderer: DlnaRenderer?) = _state.update { it.copy(renderer = renderer) }
    fun setMedia(media: DlnaMedia?) = _state.update { it.copy(media = media) }
    fun setBusy(busy: Boolean) = _state.update { it.copy(busy = busy) }

    fun updateTransport(transportState: String, positionSeconds: Double, durationSeconds: Double) {
        _state.update {
            it.copy(
                transportState = transportState,
                positionSeconds = positionSeconds,
                durationSeconds = durationSeconds,
                positionReadAtMs = System.currentTimeMillis(),
            )
        }
    }

    fun updateQueue(transform: (DlnaQueue) -> DlnaQueue) {
        _state.update { it.copy(queue = transform(it.queue)) }
    }

    fun reset() {
        _state.value = State()
    }
}
