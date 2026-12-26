package eu.kanade.tachiyomi.ui.player.cast.direct

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Desktop controller managing a live Google Direct Cast V2 session (`DirectCastSession`),
 * queue (`DirectCastQueue`), and end-of-item detection (`DirectCastEndTracker`).
 */
class DirectCastController(
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val endTracker = DirectCastEndTracker()

    private val _queue = MutableStateFlow(DirectCastQueue())
    val queue: StateFlow<DirectCastQueue> = _queue.asStateFlow()

    private val _sessionState = MutableStateFlow<DirectCastState?>(null)
    val sessionState: StateFlow<DirectCastState?> = _sessionState.asStateFlow()

    private val _connectedDevice = MutableStateFlow<DiscoveredCastDevice?>(null)
    val connectedDevice: StateFlow<DiscoveredCastDevice?> = _connectedDevice.asStateFlow()

    @Volatile
    private var activeSession: DirectCastSession? = null

    fun connect(device: DiscoveredCastDevice, onResult: (Result<Unit>) -> Unit = {}) {
        scope.launch {
            val res = runCatching {
                val session = DirectCastSession.connect(device.host, device.port)
                activeSession = session
                _connectedDevice.value = device
                launch {
                    session.state.collect { st ->
                        _sessionState.value = st
                        val media = st.media
                        if (media != null && endTracker.isEnd(media.contentId, st.isFinished || st.wasCancelled, st.failed)) {
                            val next = _queue.value.next
                            if (next != null) {
                                loadItem(next)
                            }
                        }
                    }
                }
                Unit
            }
            onResult(res)
        }
    }

    fun playNow(item: DirectCastItem) {
        _queue.update { it.playNow(item) }
        scope.launch { loadItem(item) }
    }

    fun enqueue(item: DirectCastItem) {
        _queue.update { it.enqueue(item) }
    }

    private suspend fun loadItem(item: DirectCastItem, playbackRate: Double = 1.0) {
        val session = activeSession ?: return
        endTracker.onLoad(item.contentId)
        runCatching {
            session.load(item.loadRequest, playbackRate = playbackRate)
        }.onFailure {
            endTracker.onLoadFailed()
            _queue.update { it.markFailed(item.id) }
        }
    }

    fun play() { scope.launch { runCatching { activeSession?.play() } } }
    fun pause() { scope.launch { runCatching { activeSession?.pause() } } }
    fun seek(seconds: Double) { scope.launch { runCatching { activeSession?.seek(seconds) } } }
    fun setVolume(level: Double) { scope.launch { runCatching { activeSession?.setVolume(level) } } }
    fun setMuted(muted: Boolean) { scope.launch { runCatching { activeSession?.setMuted(muted) } } }
    fun setPlaybackRate(rate: Double) { scope.launch { runCatching { activeSession?.setPlaybackRate(rate) } } }

    fun disconnect() {
        val session = activeSession
        activeSession = null
        _connectedDevice.value = null
        _sessionState.value = null
        scope.launch { runCatching { session?.disconnect() } }
    }
}
