package eu.kanade.tachiyomi.ui.player.cast.direct

import android.content.Context
import com.google.android.gms.cast.framework.CastContext
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.ui.player.cast.CastPlaybackSpeed
import eu.kanade.tachiyomi.ui.player.cast.CastProxyService
import eu.kanade.tachiyomi.ui.player.cast.CastVideoUrl
import eu.kanade.tachiyomi.ui.player.cast.EpisodeCastSender
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.util.LocalHttpServerService
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.tail.TLMR
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

/**
 * Owns the direct (Play-services-free) cast session for the whole app, so casting survives leaving
 * the player, like a Google Cast session does. It also keeps the session's [queue] and plays the
 * next video when one ends.
 */
@Inject
@SingleIn(AppScope::class)
class DirectCastController(
    context: Context,
    private val playerPreferences: PlayerPreferences,
) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val discovery = CastDeviceDiscovery(appContext)

    val devices: StateFlow<List<DirectCastDevice>> = discovery.devices
    val isScanning: StateFlow<Boolean> = discovery.isScanning

    private val _session = MutableStateFlow<DirectCastSession?>(null)
    val session: StateFlow<DirectCastSession?> = _session.asStateFlow()

    private val _device = MutableStateFlow<DirectCastDevice?>(null)

    /** Increments with every [connect]; only the latest attempt may change [device] or [session]. */
    private val connectAttempt = AtomicInteger()
    private val connecting = AtomicReference<Deferred<DirectCastSession>?>()

    /** The device of the current or connecting session. */
    val device: StateFlow<DirectCastDevice?> = _device.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<DirectCastState?> = _session
        .flatMapLatest { it?.state ?: flowOf(null) }
        .stateIn(scope, SharingStarted.Eagerly, null)

    private val _queue = MutableStateFlow(DirectCastQueue())
    val queue: StateFlow<DirectCastQueue> = _queue.asStateFlow()

    private val nextItemId = AtomicInteger()

    private val episodeSender by lazy { EpisodeCastSender(appContext) }

    private val _stoppedAtSeconds = MutableStateFlow<Double?>(null)

    /** Where Stop left the current video, while it stays stopped: a stopped receiver has nothing to resume. */
    val stoppedAtSeconds: StateFlow<Double?> = _stoppedAtSeconds.asStateFlow()

    /**
     * The ended media the queue already handled. Statuses repeat while the receiver sits idle, and
     * handling one twice skipped a video or dropped the one loaded after it.
     */
    private val endTracker = DirectCastEndTracker()

    init {
        state.onEach { state ->
            val media = state?.media ?: return@onEach
            val ended = state.isFinished || state.failed || state.wasCancelled
            if (!endTracker.isEnd(media.contentId, ended, state.failed)) return@onEach
            // A Stop from this phone keeps the video so Play can bring it back.
            if (state.wasCancelled) {
                if (_stoppedAtSeconds.value == null) _queue.update { it.dropCurrent() }
                return@onEach
            }
            if (state.failed) {
                recoverFromFailure()
            } else {
                playNextQueued()
            }
        }.launchIn(scope)
    }

    // An online episode often fails only because its link expired while it waited in the queue,
    // so it goes again with a fresh link, then from other servers. Like Google Cast's queue, a video that still can't
    // play is skipped instead of stalling the queue.
    private fun recoverFromFailure() = scope.launch {
        val item = _queue.value.current
        if (item != null && tryOtherServer(item)) return@launch
        item?.let { failed -> _queue.update { it.markFailed(failed.id) } }
        playNextQueued()
    }

    private suspend fun tryOtherServer(item: DirectCastItem): Boolean {
        val episodeId = item.episodeId ?: return false
        if (item.servedLocally || !playerPreferences.castRetryOtherServer().get()) return false
        return try {
            val request = episodeSender.retryRequest(episodeId) ?: return false
            val retried = DirectCastItem.fromLoadRequest(item.id, request.toJson().toString())
            _queue.update { it.replace(retried) }
            load(retried)
            true
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.WARN, e) { "Direct cast: couldn't send the episode from another server" }
            false
        }
    }

    private fun playNextQueued() {
        val next = _queue.value.next ?: return
        if (playerPreferences.castQueueAutoplay().get()) playQueued(next)
    }

    /** Loads the current video again, after it finished or failed. */
    suspend fun replayCurrent() {
        _queue.value.current?.let { load(it) }
    }

    fun startDiscovery() = discovery.start(scope)

    fun stopDiscovery() = discovery.stop()

    suspend fun addDeviceByIp(host: String): DirectCastDevice? = discovery.addManual(host.trim())

    /** Connects to [device], replacing any current session. Throws when the receiver cannot be reached. */
    suspend fun connect(device: DirectCastDevice): DirectCastSession {
        val attempt = connectAttempt.incrementAndGet()
        _session.value?.disconnect("Switched device")
        _session.value = null
        _device.value = device
        _queue.value = DirectCastQueue()
        _stoppedAtSeconds.value = null
        return try {
            openSession(device).also { session ->
                if (attempt != connectAttempt.get()) {
                    // A newer connect started while this one was finishing.
                    session.disconnect("Switched device")
                    throw CancellationException("Superseded by another connect")
                }
                _session.value = session
                discovery.stop()
                // CastSessionService keeps the app awake for this session, with its own notification.
                CastProxyService.stop(appContext)
                scope.launch {
                    val ended = session.awaitEnd()
                    logcat(LogPriority.INFO) { "Direct cast session ended: ${ended.endReason}" }
                    if (_session.value === session) {
                        forgetSession()
                    }
                }
            }
        } catch (e: Throwable) {
            // A failed or cancelled attempt must not clear the device of the attempt that replaced it.
            if (attempt == connectAttempt.get()) _device.value = null
            throw e
        }
    }

    /** Opens the connection in a job of its own, so [endSession] can cut it without waiting for the receiver. */
    private suspend fun openSession(device: DirectCastDevice): DirectCastSession = coroutineScope {
        val connection = async { DirectCastSession.connect(device.host, device.port) }
        connecting.getAndSet(connection)?.cancel()
        try {
            connection.await()
        } finally {
            connecting.compareAndSet(connection, null)
        }
    }

    /** Plays [loadRequest] now; what was queued still follows it. Throws when the receiver refuses it. */
    suspend fun play(
        loadRequest: String,
    ) = load(DirectCastItem.fromLoadRequest(nextItemId.incrementAndGet(), loadRequest))

    /**
     * Queues [loadRequest] after the last video, or plays it right away when the receiver has
     * nothing to play and nothing is waiting.
     *
     * @return whether it plays now.
     */
    suspend fun enqueue(loadRequest: String): Boolean {
        val media = state.value?.media
        val receiverFree = media == null || media.playerState == CastV2Protocol.PlayerState.IDLE
        // The receiver reports IDLE while it loads a video, so the current one counts until its end
        // arrives; otherwise the next episode of a batch would replace it.
        val videoWaiting = _stoppedAtSeconds.value != null ||
            (_queue.value.current != null && (media == null || endTracker.isLoadedVideoActive))
        if (receiverFree && !videoWaiting && _queue.value.upcoming.isEmpty()) {
            play(loadRequest)
            return true
        }
        _queue.update { it.enqueue(DirectCastItem.fromLoadRequest(nextItemId.incrementAndGet(), loadRequest)) }
        return false
    }

    suspend fun skipToNext() {
        _queue.value.next?.let { load(it) }
    }

    /** Goes back to the video played before, or to the start of this one when it is the first. */
    suspend fun skipToPrevious() {
        val previous = _queue.value.previous
        if (previous != null) load(previous) else _session.value?.seek(0.0)
    }

    suspend fun jumpTo(itemId: Int) {
        _queue.value.items.firstOrNull { it.id == itemId }?.let { load(it) }
    }

    fun removeFromQueue(itemId: Int) = _queue.update { it.remove(itemId) }

    fun moveInQueue(itemId: Int, index: Int) = _queue.update { it.move(itemId, index) }

    /** Puts a played video at the end of the queue. */
    fun requeue(itemId: Int) = _queue.update { it.move(itemId, it.items.size) }

    fun restoreToQueue(itemId: Int) = _queue.update { it.restore(itemId) }

    fun forget(itemId: Int) = _queue.update { it.forget(itemId) }

    /** Plays a removed video now; it goes back into the queue right after the current one. */
    suspend fun playRemoved(itemId: Int) {
        val (queue, item) = _queue.value.takeRemoved(itemId)
        item ?: return
        _queue.value = queue
        load(item)
    }

    /** Sets the speed of what plays now; see [CastPlaybackSpeed] for when it starts over. */
    suspend fun setPlaybackSpeed(speed: Float) {
        playerPreferences.castPlaybackSpeed().set(speed)
        if (state.value?.media != null) _session.value?.setPlaybackRate(speed.toDouble())
    }

    // A queued video loads at the speed chosen now, not the one it was queued with.
    private suspend fun load(item: DirectCastItem, startSeconds: Double? = null) {
        val session = _session.value ?: throw IllegalStateException("No direct cast session")
        // A downloaded episode is served by the local server, which may have stopped while it waited.
        if (item.servedLocally) LocalHttpServerService.start(appContext)
        endTracker.onLoad(item.contentId)
        if (!_queue.value.isCurrentEpisode(item)) CastPlaybackSpeed(playerPreferences).startOver()
        try {
            session.load(item.loadRequest, playerPreferences.castPlaybackSpeed().get().toDouble(), startSeconds)
        } catch (e: Throwable) {
            endTracker.onLoadFailed()
            throw e
        }
        _stoppedAtSeconds.value = null
        _queue.update { current ->
            val queue = current.copy(failedIds = current.failedIds - item.id)
            if (queue.items.any { it.id == item.id }) queue.jumpTo(item.id) else queue.playNow(item)
        }
    }

    private fun playQueued(item: DirectCastItem) = scope.launch {
        try {
            load(item)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.ERROR, e) { "Direct cast: couldn't play the next queued video" }
            appContext.toast(TLMR.strings.cast_error_loading)
        }
    }

    /** Stops the current video and keeps the connection and the queue; [resumeStopped] brings it back. */
    suspend fun stopVideo() {
        val session = _session.value ?: return
        if (_queue.value.current != null) {
            _stoppedAtSeconds.value = state.value?.estimatedPositionSeconds(System.currentTimeMillis()) ?: 0.0
        }
        session.stopMedia()
    }

    /** Loads the stopped video again where it was; if it can't, it leaves the queue. */
    suspend fun resumeStopped() {
        val item = _queue.value.current ?: return
        val start = _stoppedAtSeconds.value ?: return
        try {
            load(item, start)
        } catch (e: Exception) {
            _stoppedAtSeconds.value = null
            _queue.update { it.dropCurrent() }
            throw e
        }
    }

    private fun forgetSession() {
        _session.value = null
        _device.value = null
        _queue.value = DirectCastQueue()
        _stoppedAtSeconds.value = null
        // The LAN servers started for this receiver are not needed any more.
        val googleActive = runCatching {
            CastContext.getSharedInstance(appContext).sessionManager.currentCastSession?.let {
                it.isConnected || it.isConnecting
            } == true
        }.getOrDefault(false)
        if (!googleActive) CastVideoUrl.stop(appContext)
    }

    /**
     * Forgets the session at once, or the connection being made, and closes the receiver's app in the
     * background: a slow receiver must not keep this backend in use.
     */
    fun endSession() {
        val session = _session.value
        if (session == null && _device.value == null) return
        connectAttempt.incrementAndGet()
        connecting.getAndSet(null)?.cancel()
        forgetSession()
        if (session != null) scope.launch { session.stop() }
    }

    /** Stops playback on the receiver and closes its media app. */
    suspend fun stop() {
        _session.value?.stop()
    }
}
