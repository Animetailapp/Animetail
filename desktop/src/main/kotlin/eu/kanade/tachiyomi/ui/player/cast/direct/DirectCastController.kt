package eu.kanade.tachiyomi.ui.player.cast.direct

import eu.kanade.tachiyomi.ui.player.cast.CastPlaybackSpeed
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
 * queue (`DirectCastQueue`), end-of-item detection (`DirectCastEndTracker`), and
 * episode playback speed policy (`CastPlaybackSpeed`).
 */
class DirectCastController(
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    rememberSpeed: () -> Boolean = { false },
) {
    private val endTracker = DirectCastEndTracker()

    val playbackSpeed = CastPlaybackSpeed(
        rememberSpeed = rememberSpeed,
        onSendSpeed = { rate -> setPlaybackRate(rate) },
    )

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
                        val currentItem = _queue.value.current
                        val episodeKey = currentItem?.episodeId ?: currentItem?.id
                        playbackSpeed.onStatusUpdated(
                            episodeId = episodeKey,
                            isIdle = media == null || media.playerState == CastV2Protocol.PlayerState.IDLE,
                            isPlaying = st.isPlaying,
                            receiverRate = media?.playbackRate ?: 1.0,
                        )
                        if (media != null &&
                            endTracker.isEnd(media.contentId, st.isFinished || st.wasCancelled, st.failed)
                        ) {
                            val next = _queue.value.next
                            if (next != null) {
                                val prevKey = episodeKey
                                _queue.update { it.jumpTo(next.id) }
                                val nextRate = playbackSpeed.forLoad(prevKey, next.episodeId ?: next.id)
                                loadItem(next, playbackRate = nextRate)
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
        val prevKey = _queue.value.current?.let { it.episodeId ?: it.id }
        _queue.update { it.playNow(item) }
        val rate = playbackSpeed.forLoad(prevKey, item.episodeId ?: item.id)
        scope.launch { loadItem(item, playbackRate = rate) }
    }

    suspend fun loadNow(item: DirectCastItem, startSeconds: Double? = null): Result<Unit> {
        val session = activeSession ?: return Result.failure(IllegalStateException("Not connected to Cast device"))
        val prevKey = _queue.value.current?.let { it.episodeId ?: it.id }
        _queue.update { it.playNow(item) }
        val rate = playbackSpeed.forLoad(prevKey, item.episodeId ?: item.id)
        endTracker.onLoad(item.contentId)
        return runCatching {
            session.load(item.loadRequest, playbackRate = rate, startSeconds = startSeconds)
        }.onFailure {
            endTracker.onLoadFailed()
            _queue.update { q -> q.markFailed(item.id) }
        }
    }

    fun enqueue(item: DirectCastItem) {
        _queue.update { it.enqueue(item) }
    }

    fun choosePlaybackSpeed(speed: Float) {
        playbackSpeed.choose(speed)
    }

    private suspend fun loadItem(
        item: DirectCastItem,
        playbackRate: Double = playbackSpeed.current.toDouble(),
    ) {
        val session = activeSession ?: return
        endTracker.onLoad(item.contentId)
        runCatching {
            session.load(item.loadRequest, playbackRate = playbackRate)
        }.onFailure {
            endTracker.onLoadFailed()
            _queue.update { it.markFailed(item.id) }
        }
    }

    fun play() {
        scope.launch { runCatching { activeSession?.play() } }
    }
    fun pause() {
        scope.launch { runCatching { activeSession?.pause() } }
    }
    fun seek(seconds: Double) {
        scope.launch { runCatching { activeSession?.seek(seconds) } }
    }
    fun setVolume(level: Double) {
        scope.launch { runCatching { activeSession?.setVolume(level) } }
    }
    fun setMuted(muted: Boolean) {
        scope.launch { runCatching { activeSession?.setMuted(muted) } }
    }
    fun setPlaybackRate(rate: Double) {
        scope.launch { runCatching { activeSession?.setPlaybackRate(rate) } }
    }
    fun stopMedia() {
        scope.launch { runCatching { activeSession?.stopMedia() } }
    }

    fun disconnect() {
        val session = activeSession
        activeSession = null
        _connectedDevice.value = null
        _sessionState.value = null
        scope.launch { runCatching { session?.disconnect() } }
    }
}
