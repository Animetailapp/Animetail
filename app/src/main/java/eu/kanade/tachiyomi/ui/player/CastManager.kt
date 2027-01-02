package eu.kanade.tachiyomi.ui.player

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import com.google.android.gms.cast.MediaLoadRequestData
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.MediaSeekOptions
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.TextTrackStyle
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.media.MediaQueue
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.ui.player.cast.CastAutoplay
import eu.kanade.tachiyomi.ui.player.cast.CastBackend
import eu.kanade.tachiyomi.ui.player.cast.CastCodecProbe
import eu.kanade.tachiyomi.ui.player.cast.CastEpisodeInfo
import eu.kanade.tachiyomi.ui.player.cast.CastEpisodeInfoReader
import eu.kanade.tachiyomi.ui.player.cast.CastMediaBuilder
import eu.kanade.tachiyomi.ui.player.cast.CastPlaybackSpeed
import eu.kanade.tachiyomi.ui.player.cast.CastProgressSync
import eu.kanade.tachiyomi.ui.player.cast.CastSessionListener
import eu.kanade.tachiyomi.ui.player.cast.EpisodeCastSender
import eu.kanade.tachiyomi.ui.player.cast.ExpandedControlsActivity
import eu.kanade.tachiyomi.ui.player.cast.GoogleCastLastSeenQueue
import eu.kanade.tachiyomi.ui.player.cast.GoogleCastQueueHistory
import eu.kanade.tachiyomi.ui.player.cast.GoogleCastQueueTracker
import eu.kanade.tachiyomi.ui.player.cast.GoogleCastReconnection
import eu.kanade.tachiyomi.ui.player.cast.GoogleCastStoppedQueue
import eu.kanade.tachiyomi.ui.player.cast.RemotePlayerStatus
import eu.kanade.tachiyomi.ui.player.cast.clearGoogleCastQueue
import eu.kanade.tachiyomi.ui.player.cast.components.BorderStyle
import eu.kanade.tachiyomi.ui.player.cast.components.SubtitleSettings
import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastActivity
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastController
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastSession
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastState
import eu.kanade.tachiyomi.ui.player.cast.direct.ui.CastPlaybackStatus
import eu.kanade.tachiyomi.ui.player.cast.endStaleSession
import eu.kanade.tachiyomi.ui.player.cast.googleCastPlaybackStatus
import eu.kanade.tachiyomi.ui.player.cast.isPlayServicesAvailable
import eu.kanade.tachiyomi.ui.player.cast.relativeSeekTarget
import eu.kanade.tachiyomi.ui.player.cast.seekBy
import eu.kanade.tachiyomi.ui.player.cast.staleCastSessions
import eu.kanade.tachiyomi.ui.player.settings.CastSubtitlePreferences
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import logcat.LogPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.tail.TLMR
import java.util.LinkedList
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.seconds

// Half-second checks; a receiver app may take this long to start on the device.
private const val CONNECT_ATTEMPTS = 60
private val VIDEO_WAIT = 20.seconds

// Shared by every manager: the player and the cast controls each have one, and the player is
// recreated while casting.
@Volatile
private var autoSentSessionId: String? = null

class CastManager(
    val activity: ComponentActivity,
    val preferenceStore: PreferenceStore,
) : PlayerViewModel.CastRemote {
    enum class CastState {
        CONNECTED,
        DISCONNECTED,
        CONNECTING,
    }

    data class CastDevice(
        val id: String,
        val name: String,
        val isConnected: Boolean = false,
        val isSelected: Boolean = false,
        val model: String? = null,
    )

    data class CastMedia(
        val title: String,
        val subtitle: String,
        val thumbnail: String?,
    )

    private val context = activity.applicationContext
    private val viewModel by lazy {
        when (activity) {
            is PlayerActivity -> {
                activity.viewModels<PlayerViewModel> { activity.appGraph.viewModelFactory }.value
            }

            else -> null
        }
    }
    private val player by lazy { (activity as? PlayerActivity)?.player }
    private val mpv by lazy { viewModel?.mpv }
    private val playerPreferences: PlayerPreferences by lazy {
        viewModel?.playerPreferences ?: PlayerPreferences(preferenceStore)
    }
    private val subtitlePreferences = CastSubtitlePreferences(preferenceStore)
    private val codecProbe by lazy { CastCodecProbe(context.appGraph.networkHelper.client) }
    private val mediaBuilder by lazy {
        viewModel?.let { CastMediaBuilder(context) }
    }
    private val episodeInfoReader by lazy { CastEpisodeInfoReader(context) }

    private suspend fun castEpisodeInfo(): CastEpisodeInfo {
        val viewModel = viewModel!!
        val episode = viewModel.currentEpisode.value
        return episodeInfoReader.read(
            anime = viewModel.currentAnime.value,
            episodeId = episode?.id,
            episodeName = episode?.name.orEmpty(),
            source = viewModel.currentSource.value,
        )
    }

    private val mediaRouter by lazy {
        androidx.mediarouter.media.MediaRouter.getInstance(context)
    }

    private val _castState = MutableStateFlow(CastState.DISCONNECTED)
    val castState: StateFlow<CastState> = _castState.asStateFlow()

    private var castContext: CastContext? = null
    var castSession: CastSession? = null
    private var sessionListener: CastSessionListener? = null
    private var observedMediaClient: RemoteMediaClient? = null
    private var castProgressJob: Job? = null
    private var directSessionJob: Job? = null

    private var connectedDevice: GoogleCastStoppedQueue.Device? = null
    private val lastSeenQueue = GoogleCastLastSeenQueue { _queueItems.value }
    private var discoveryRetryJob: Job? = null
    private var mediaRouterCallback: androidx.mediarouter.media.MediaRouter.Callback? = null

    private val isCastApiAvailable: Boolean
        get() = try {
            val availability = com.google.android.gms.common.GoogleApiAvailability.getInstance()
            val resultCode = availability.isGooglePlayServicesAvailable(context)
            resultCode == com.google.android.gms.common.ConnectionResult.SUCCESS ||
                resultCode == com.google.android.gms.common.ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED
        } catch (_: Throwable) {
            true
        }

    private val mediaQueue = LinkedList<MediaQueueItem>()
    private var isLoadingMedia = false
    private var qualitySelectionJob: Job? = null

    private val _queueItems = MutableStateFlow<List<MediaQueueItem>>(emptyList())
    val queueItems: StateFlow<List<MediaQueueItem>> = _queueItems.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val remotePlayerStatus = MutableStateFlow<RemotePlayerStatus?>(null)

    /** What the Google Cast receiver is doing, for the status pill next to the current episode. */
    val playbackStatus: StateFlow<CastPlaybackStatus> = combine(
        _castState,
        _isLoading,
        remotePlayerStatus,
        ::googleCastPlaybackStatus,
    ).stateIn(activity.lifecycleScope, SharingStarted.Eagerly, CastPlaybackStatus.NOTHING_LOADED)

    private val _availableDevices = MutableStateFlow<List<CastDevice>>(emptyList())
    val availableDevices: StateFlow<List<CastDevice>> = _availableDevices.asStateFlow()

    private val _currentMedia = MutableStateFlow<CastMedia?>(null)
    val currentMedia: StateFlow<CastMedia?> = _currentMedia.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _volume = MutableStateFlow(1f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _positionSeconds = MutableStateFlow(0.0)

    /** The receiver's playback position, refreshed while a session is connected. */
    val positionSeconds: StateFlow<Double> = _positionSeconds.asStateFlow()

    private val _durationSeconds = MutableStateFlow(0.0)
    val durationSeconds: StateFlow<Double> = _durationSeconds.asStateFlow()

    private val preferredBackend = playerPreferences.castBackend().get()

    /**
     * The backend this screen casts with. Google Cast needs working Play services; without them
     * `CastContext.getSharedInstance` throws and no cast route is ever discovered, so the automatic
     * choice falls back to the direct CastV2 client. A direct session that is already connected
     * keeps its backend, so changing the setting mid-cast does not leave it without controls.
     */
    val backend: CastBackend

    /** Whether the receiver already plays [episodeId], so reopening the player must not reload it. */
    fun isCastingEpisode(episodeId: Long?): Boolean {
        // A direct receiver that is still loading the episode has no position yet, but it has the episode.
        val hasEpisode = backend == CastBackend.DIRECT || hasRemoteMedia()
        return episodeId != null && hasEpisode && remoteEpisodeId() == episodeId
    }

    private var playerJob: Job? = null

    /** Lets autoplay hand the end of the cast episode to this player, which loads the next one itself. */
    private val attachedPlayer = object : CastAutoplay.AttachedPlayer {
        override val castingEpisodeId: Long?
            get() = viewModel?.takeIf { it.isCasting.value }?.currentEpisode?.value?.id

        // Behind another screen, like the cast controls, the player doesn't load videos.
        override val loadsVideos: Boolean
            get() = player?.isExiting == false

        override val nextEpisodeId: Long?
            get() = viewModel?.nextEpisodeId()

        override fun onReceiverFinished(advance: Boolean) {
            viewModel?.onCastFinished(advance)
        }
    }

    private val directController: DirectCastController? by lazy {
        if (backend == CastBackend.DIRECT) context.appGraph.directCastController else null
    }

    private val googleScanning = MutableStateFlow(false)

    /** True while either backend looks for devices. MediaRouter has no scan state, so Google's search is timed. */
    val isScanning: StateFlow<Boolean> by lazy {
        directController?.isScanning ?: googleScanning.asStateFlow()
    }

    private val castRouteSelector by lazy {
        androidx.mediarouter.media.MediaRouteSelector.Builder()
            .addControlCategory(
                com.google.android.gms.cast.CastMediaControlIntent.categoryForCast(
                    com.google.android.gms.cast.CastMediaControlIntent.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID,
                ),
            )
            .build()
    }

    init {
        val direct = context.appGraph.directCastController
        var resolved = if (direct.session.value != null || direct.interrupted.value != null) {
            CastBackend.DIRECT
        } else {
            CastBackend.resolve(
                preference = preferredBackend,
                playServicesAvailable = preferredBackend != CastBackend.DIRECT && isPlayServicesAvailable(context),
            )
        }
        if (resolved == CastBackend.GOOGLE_CAST && !initializeCast() && preferredBackend == CastBackend.AUTO) {
            resolved = CastBackend.DIRECT
        }
        backend = resolved
        logcat(LogPriority.INFO) { "Cast backend: $backend (preference $preferredBackend)" }
        if (backend == CastBackend.DIRECT) observeDirectSession()
        viewModel?.let { vm ->
            vm.castRemote = this
            context.appGraph.castAutoplay.attach(attachedPlayer)
            playerJob = activity.lifecycleScope.launch { followPlayer(vm) }
        }
    }

    private suspend fun followPlayer(vm: PlayerViewModel) {
        // Every path that changes the cast state goes through _castState, so mirror it here.
        castState.collect { updatePlayerCasting(vm, casting = it == CastState.CONNECTED) }
    }

    private fun updatePlayerCasting(vm: PlayerViewModel, casting: Boolean) {
        val ended = vm.isCasting.value && !casting
        vm.isCasting.value = casting
        if (ended) vm.onCastEnded()
    }

    private fun initializeCast(): Boolean {
        return try {
            castContext = CastContext.getSharedInstance(context.applicationContext)
            sessionListener = CastSessionListener(this)
            registerSessionListener()
            true
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) { "Google Cast is unavailable" }
            false
        }
    }

    // Session Management
    fun registerSessionListener() {
        sessionListener?.let { listener ->
            castContext?.sessionManager?.addSessionManagerListener(listener, CastSession::class.java)
        }
    }

    fun unregisterSessionListener() {
        sessionListener?.let { listener ->
            castContext?.sessionManager?.removeSessionManagerListener(listener, CastSession::class.java)
        }
    }

    private var multicastLock: android.net.wifi.WifiManager.MulticastLock? = null

    private fun acquireMulticastLock() {
        try {
            val wifiManager = context.getSystemService(
                android.content.Context.WIFI_SERVICE,
            ) as? android.net.wifi.WifiManager
            if (multicastLock == null) {
                multicastLock = wifiManager?.createMulticastLock("animetail_cast_multicast_lock")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (multicastLock?.isHeld == false) {
                multicastLock?.acquire()
                android.util.Log.d("CastDebug", "MulticastLock acquired successfully")
            }
        } catch (e: Exception) {
            android.util.Log.e("CastDebug", "Failed to acquire MulticastLock", e)
        }
    }

    private fun releaseMulticastLock() {
        try {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
                android.util.Log.d("CastDebug", "MulticastLock released")
            }
            multicastLock = null
        } catch (e: Exception) {
            android.util.Log.e("CastDebug", "Failed to release MulticastLock", e)
        }
    }

    /** [cleanup] for a manager replaced while its screen stays open, handing playback back to the phone. */
    fun release() {
        if (_castState.value != CastState.DISCONNECTED) onSessionEnded()
        cleanup()
        // Not left to followPlayer, which cleanup just ended.
        viewModel?.let { updatePlayerCasting(it, casting = false) }
    }

    fun cleanup() {
        if (viewModel?.castRemote === this) viewModel?.castRemote = null
        playerJob?.cancel()
        context.appGraph.castAutoplay.detach(attachedPlayer)
        directController?.stopDiscovery()
        directSessionJob?.cancel()
        discoveryRetryJob?.cancel()
        castProgressJob?.cancel()
        qualitySelectionJob?.cancel()
        connectionJob?.cancel()
        mediaRouterCallback?.let { mediaRouter.removeCallback(it) }
        mediaRouterCallback = null
        releaseMulticastLock()
        observeMediaClient(null)
        unregisterSessionListener()
        castSession = null
    }

    // Session Callbacks
    fun onSessionConnected(session: CastSession) {
        CastProgressSync.start(activity)
        castSession = session
        updateCastState(CastState.CONNECTED)
        startTrackingCastProgress()
        updateCurrentMedia()
        updateQueueItems()
        if (continuesLostCast()) {
            GoogleCastReconnection.resume(context, session)
        } else {
            sendOncePerSession(session)
        }
        observeMediaClient(session.remoteMediaClient)
        session.castDevice?.let {
            connectedDevice =
                GoogleCastStoppedQueue.Device(it.deviceId, it.friendlyName.orEmpty())
        }
    }

    /**
     * Whether a new connection picks the lost video up instead of sending the player's. Every screen hears
     * the connection, so only the visible one answers.
     */
    private fun continuesLostCast(): Boolean {
        if (GoogleCastStoppedQueue.lostDevice.value == null) return false
        if (GoogleCastReconnection.isRunning.value) return true
        val lost = GoogleCastStoppedQueue.stopped.value ?: return false
        if (!activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return false
        val playerEpisode = viewModel?.currentEpisode?.value?.id ?: return viewModel == null
        return playerEpisode == CastProgressSync.episodeId(lost.media.customData)
    }

    /** The device is out of reach. The framework may still get it back by itself. */
    fun onSessionSuspended(session: CastSession) {
        if (session !== castSession || !playerPreferences.castKeepQueueOnDrop().get()) return
        keepLostCast(session)
        if (GoogleCastStoppedQueue.lostDevice.value != null) updateCastState(CastState.DISCONNECTED)
    }

    private fun keepLostCast(session: CastSession?) {
        if (GoogleCastStoppedQueue.stopped.value == null) {
            lastSeenQueue.forDroppedSession((session ?: castSession)?.remoteMediaClient)
                ?.let(GoogleCastStoppedQueue::save)
        }
        connectedDevice?.let(GoogleCastStoppedQueue::loseDevice)
    }

    /**
     * @param session the session that ended; a stale one that was replaced leaves the new connection alone.
     * @param unexpected the connection dropped rather than the user disconnecting.
     */
    fun onSessionEnded(session: CastSession? = null, unexpected: Boolean = false) {
        val connectedSession = castContext?.sessionManager?.currentCastSession?.takeIf { it.isConnected }
            ?: castSession?.takeIf { it.isConnected }
        if (session != null && !staleCastSessions.endDisconnects(session, _castState.value, connectedSession)) {
            if (castSession === session) castSession = null
            return
        }
        castProgressJob?.cancel()
        val keepsQueue = unexpected && playerPreferences.castKeepQueueOnDrop().get()
        if (keepsQueue) keepLostCast(session)
        lastSeenQueue.clear()
        observeMediaClient(null)
        val lastPosition = getCurrentCastPosition()
        if (lastPosition > 0) reportCastPosition(lastPosition)
        castSession = null
        if (!keepsQueue) GoogleCastStoppedQueue.clear()
        GoogleCastQueueTracker.clear()
        _queueItems.value = emptyList()
        updateCastState(CastState.DISCONNECTED)
        viewModel?.resumeFromCast()
    }

    fun onSessionStartFailed() {
        castProgressJob?.cancel()
        castSession = null
        updateCastState(CastState.DISCONNECTED)
        _availableDevices.value = _availableDevices.value.map { device ->
            device.copy(isSelected = false, isConnected = false)
        }
        if (preferredBackend == CastBackend.AUTO) {
            showToast(context.stringResource(TLMR.strings.cast_google_failed_try_direct))
        } else {
            showConnectionErrorToast()
        }
    }

    fun updateCastState(state: CastState) {
        _castState.value = state
        if (state == CastState.CONNECTED) mpv?.setPropertyBoolean("pause", true)
        activity.invalidateOptionsMenu()
    }

    // Quality Selection
    fun handleQualitySelection() {
        // Every session used to add another collector, and each one sent the video again.
        qualitySelectionJob?.cancel()
        if (continuesLostCast()) return
        qualitySelectionJob = viewModel?.hosterList?.filter { it.isNotEmpty() }
            ?.onEach { videos ->
                val hasQueueItems = (castSession?.remoteMediaClient?.mediaQueue?.itemCount ?: 0) > 0
                val hasMultipleQualities = videos.size > 1

                if (!hasQueueItems && !hasMultipleQualities) {
                    loadRemoteMedia()
                }
            }
            ?.launchIn(viewModel!!.viewModelScope)
    }

    fun removeQueueItem(itemId: Int) {
        val item = _queueItems.value.firstOrNull { it.itemId == itemId }
        remoteClient()?.queueRemoveItem(itemId, null)?.setResultCallback { result ->
            if (result.status.isSuccess) {
                item?.let(GoogleCastQueueHistory::add)
                updateQueueItems()
            }
        }
    }

    /** Deletes a played or removed video from the history for good. */
    fun forgetQueueItem(itemId: Int) {
        if (GoogleCastQueueHistory.take(itemId) != null) return
        remoteClient()?.queueRemoveItem(itemId, null)?.setResultCallback { updateQueueItems() }
    }

    /** Puts a played video at the end of the queue. */
    fun requeueItem(itemId: Int) {
        moveQueueItem(itemId, _queueItems.value.lastIndex.coerceAtLeast(0))
    }

    /** Puts a removed video back at the end of the queue. */
    fun restoreQueueItem(itemId: Int) {
        val item = GoogleCastQueueHistory.take(itemId) ?: return
        remoteClient()?.queueAppendItem(item.asNewQueueItem(), null)?.setResultCallback { updateQueueItems() }
    }

    /** Plays a removed video now, back in the queue right after the current one. */
    fun playRemovedQueueItem(itemId: Int) {
        val item = GoogleCastQueueHistory.take(itemId) ?: return
        val client = remoteClient() ?: return
        val items = _queueItems.value
        val currentIndex = items.indexOfFirst { it.itemId == GoogleCastQueueTracker.currentItemId(client) }
        val insertBefore = items.getOrNull(currentIndex + 1)?.itemId ?: MediaQueueItem.INVALID_ITEM_ID
        client.queueInsertAndPlayItem(item.asNewQueueItem(), insertBefore, null)
            .setResultCallback { updateQueueItems() }
    }

    // The receiver gives every inserted item a new id; reusing the old one makes it refuse the item.
    private fun MediaQueueItem.asNewQueueItem(): MediaQueueItem = MediaQueueItem.Builder(this).clearItemId().build()

    /** Plays a queued or already played video now. */
    fun jumpToQueueItem(itemId: Int) {
        CastProgressSync.onQueueJump(context)
        activity.lifecycleScope.launch { jumpToQueueItem(itemId, savedPositionMs(itemId)) }
    }

    private fun jumpToQueueItem(itemId: Int, positionMs: Long?) {
        if (GoogleCastStoppedQueue.lostDevice.value != null) {
            GoogleCastStoppedQueue.stopped.value?.startingAt(itemId, positionMs ?: 0)
                ?.let(GoogleCastStoppedQueue::save)
            GoogleCastReconnection.start(context)
            return
        }
        val client = remoteClient() ?: return
        val stopped = GoogleCastStoppedQueue.stopped.value
        if (stopped != null) return resumeStoppedQueueAt(client, stopped, itemId, positionMs ?: 0)
        val jump = if (positionMs == null) {
            client.queueJumpToItem(itemId, null)
        } else {
            client.queueJumpToItem(itemId, positionMs, null)
        }
        jump.setResultCallback { result ->
            if (result.status.isSuccess) {
                updateQueueItems()
            }
        }
    }

    // The receiver would start the video where it was when it was queued, not where it was left.
    private suspend fun savedPositionMs(itemId: Int): Long? {
        val media = GoogleCastStoppedQueue.stopped.value?.items?.firstOrNull { it.itemId == itemId }?.media
            ?: GoogleCastQueueTracker.mediaOf(itemId)
        return CastProgressSync.episodeId(media?.customData)?.let { EpisodeCastSender(context).savedPositionMs(it) }
    }

    // A stopped receiver has no queue to jump in, so the kept one is loaded at the chosen video.
    private fun resumeStoppedQueueAt(
        client: RemoteMediaClient,
        stopped: GoogleCastStoppedQueue.Stopped,
        itemId: Int,
        positionMs: Long,
    ) {
        val speed = CastPlaybackSpeed(context.appGraph.playerPreferences).current
        val chosen = stopped.startingAt(itemId, positionMs) ?: return
        val request = GoogleCastStoppedQueue.resumeRequest(chosen, speed.toDouble())
        client.load(request).setResultCallback { result ->
            if (result.status.isSuccess) {
                GoogleCastStoppedQueue.clear()
                updateQueueItems()
            } else {
                showLoadErrorToast()
            }
        }
    }

    fun moveQueueItem(itemId: Int, newIndex: Int) {
        remoteClient()?.queueMoveItemToNewIndex(itemId, newIndex, null)?.setResultCallback { result ->
            if (result.status.isSuccess) {
                updateQueueItems()
            }
        }
    }

    // Media Loading & Progress Tracking

    /**
     * Sends [video] to the cast device, or the video playing on the phone when it's null.
     *
     * @param openControls opens the cast controls once it plays; false when the player goes on to
     * another episode by itself.
     */
    @SuppressLint("SuspiciousIndentation")
    fun loadRemoteMedia(video: Video? = null, openControls: Boolean = true) {
        if (backend == CastBackend.DIRECT) return loadDirectMedia(video, openControls)
        if (!isCastApiAvailable || isLoadingMedia) return
        val remoteMediaClient = castSession?.remoteMediaClient ?: return
        if (mediaBuilder == null || viewModel == null) return

        activity.lifecycleScope.launch {
            try {
                isLoadingMedia = true
                _isLoading.value = true
                // Right after connecting the phone may still be resolving the video.
                val castVideo = video ?: withTimeoutOrNull(VIDEO_WAIT) {
                    viewModel!!.currentVideo.filterNotNull().first()
                }
                if (castVideo == null) {
                    showLoadErrorToast()
                    return@launch
                }
                // The player's video is sent as it is, so AV1 only gets a warning here.
                if (playerPreferences.castSkipAv1Videos().get() && codecProbe.isAv1(castVideo)) {
                    context.toast(TLMR.strings.cast_av1_warning)
                }

                // A request that never answers would keep isLoadingMedia set, and with it every
                // later send, including "send again", would be ignored until reconnecting.
                val mediaInfo = withTimeout(VIDEO_WAIT) { mediaBuilder!!.buildMediaInfo(castVideo, castEpisodeInfo()) }

                updateQueueItems()
                // Picking a quality or sending again replaces what the device plays.
                remoteMediaClient.load(
                    MediaLoadRequestData.Builder()
                        .setMediaInfo(mediaInfo)
                        // A video the user sends plays right away; the autoplay setting is about
                        // moving on to the next episode.
                        .setAutoplay(true)
                        .setCurrentTime(castStartPositionMs())
                        .setPlaybackRate(playerPreferences.castPlaybackSpeed().get().toDouble())
                        .build(),
                ).setResultCallback { onLoadResult(it, openControls) }
                updateQueueItems()
                _castState.value = CastState.CONNECTED
            } catch (e: Exception) {
                logcat(LogPriority.ERROR) { "Error loading media: ${e.message}" }
                showLoadErrorToast()
            } finally {
                isLoadingMedia = false
                _isLoading.value = false
            }
        }
    }

    /**
     * Sends the phone's video when [session] has nothing loaded, only once per session: some
     * devices (and microG) never report the media status, and resending on every return to the
     * player reopened the cast controls in a loop.
     */
    private fun sendOncePerSession(session: CastSession) {
        if (viewModel == null || mediaBuilder == null) return
        if (session.remoteMediaClient?.hasMediaSession() == true) return
        val sessionId = session.sessionId ?: System.identityHashCode(session).toString()
        if (sessionId == autoSentSessionId) return
        autoSentSessionId = sessionId
        loadRemoteMedia()
    }

    // The device answers asynchronously; without this a rejected video failed silently and the
    // receiver kept showing that no media was selected.
    private fun onLoadResult(result: RemoteMediaClient.MediaChannelResult, openControls: Boolean) {
        if (!result.status.isSuccess) {
            logcat(LogPriority.ERROR) { "Cast device couldn't load the video: ${result.status}" }
            showLoadErrorToast()
            return
        }
        val lostQueue = GoogleCastStoppedQueue.stopped.value.takeIf { GoogleCastStoppedQueue.lostDevice.value != null }
        GoogleCastStoppedQueue.clear()
        // The new video replaces the lost one; what waited after it still follows.
        lostQueue?.upcoming?.map { it.asNewQueueItem() }?.takeIf { it.isNotEmpty() }?.let { upcoming ->
            remoteClient()?.queueInsertItems(upcoming.toTypedArray(), MediaQueueItem.INVALID_ITEM_ID, null)
        }
        // The phone's player is paused while casting, so the cast controls take its place.
        if (openControls) activity.startActivity(Intent(activity, ExpandedControlsActivity::class.java))
    }

    private fun showLoadErrorToast() {
        activity.runOnUiThread {
            Toast.makeText(
                context,
                context.stringResource(TLMR.strings.cast_error_loading),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    private fun startTrackingCastProgress() {
        castProgressJob?.cancel()
        castProgressJob = activity.lifecycleScope.launch {
            while (isSessionConnected()) {
                // A connected device with nothing loaded reports 0, which would keep overwriting the
                // position of the video playing on the phone.
                if (hasRemoteMedia()) {
                    val currentPosition = getCurrentCastPosition()
                    lastSeenQueue.updatePosition(currentPosition)
                    _positionSeconds.value = currentPosition / 1000.0
                    _durationSeconds.value = getCastDuration() / 1000.0
                    reportCastPosition(currentPosition)
                }
                viewModel?.onCastPlayingChanged(isRemotePlaying())
                delay(500)
            }
        }
    }

    private fun isRemotePlaying(): Boolean = when (backend) {
        CastBackend.DIRECT -> directController?.state?.value?.isPlaying == true
        else -> castSession?.remoteMediaClient?.isPlaying == true
    }

    // region CastRemote: the player's own controls while casting

    override fun play() {
        if (backend == CastBackend.DIRECT) {
            return directCommand {
                // A stopped video has nothing to play on the receiver any more; it's loaded again.
                if (directController?.stoppedAtSeconds?.value != null) directController?.resumeStopped() else it.play()
            }
        }
        castSession?.remoteMediaClient?.play()
    }

    override fun pause() {
        if (backend == CastBackend.DIRECT) return directCommand { it.pause() }
        castSession?.remoteMediaClient?.pause()
    }

    override fun seekBy(offsetSeconds: Int) = seekRelative(offsetSeconds)

    override fun stepVolume(delta: Float) = setVolume(_volume.value + delta)

    // endregion

    /**
     * Where a video sent from the player starts. The phone stays paused where casting began, so
     * sending the episode again (another quality, "send again", after reconnecting) continues from
     * what the device played: its live position, or the last one it reported, even if it stopped
     * or was lost since.
     */
    private fun castStartPositionMs(): Long {
        val episodeId = viewModel?.currentEpisode?.value?.id
        episodeId?.let { CastProgressSync.livePositionMs(context, it) }?.let { return it }
        episodeId?.let { CastProgressSync.lastSeenPositionMs(it) }?.let { return it }
        // The seek bar still shows the previous episode's position on the device when a new one loads.
        mpv?.getPropertyInt("time-pos")?.takeIf { it > 0 }?.let { return it * 1000L }
        return viewModel?.takeIf { !it.isCasting.value }?.pos?.value?.let { (it * 1000).toLong() } ?: 0L
    }

    private fun reportCastPosition(positionMs: Long) {
        viewModel?.updateCastProgress(positionMs / 1000f, getCastDuration() / 1000f, remoteEpisodeId())
    }

    private fun isSessionConnected(): Boolean = when (backend) {
        CastBackend.DIRECT -> directController?.state?.value?.phase == DirectCastState.Phase.CONNECTED
        else -> castSession?.isConnected == true
    }

    private fun getCurrentCastPosition(): Long = when (backend) {
        CastBackend.DIRECT ->
            directController?.state?.value
                ?.estimatedPositionSeconds(System.currentTimeMillis())
                ?.let { (it * 1000).toLong() }
                ?: 0

        else -> castSession?.remoteMediaClient?.approximateStreamPosition ?: 0
    }

    // A video the device failed to load (or finished) stays as an idle session at position 0;
    // following it reset the phone's position, which playback then resumed from.
    private fun hasRemoteMedia(): Boolean = when (backend) {
        CastBackend.DIRECT -> directController?.state?.value?.isPlayingOrPaused == true

        else -> castSession?.remoteMediaClient?.let { client ->
            client.hasMediaSession() && client.playerState != MediaStatus.PLAYER_STATE_IDLE &&
                client.playerState != MediaStatus.PLAYER_STATE_UNKNOWN
        } == true
    }

    /** The library episode the device plays, from the custom data it was loaded with. */
    private fun remoteEpisodeId(): Long? = when (backend) {
        CastBackend.DIRECT -> CastProgressSync.episodeId(directController?.state?.value?.media?.customData)
        else -> castSession?.remoteMediaClient?.let(CastProgressSync::episodeId)
    }

    private fun getCastDuration(): Long = when (backend) {
        CastBackend.DIRECT -> directController?.state?.value?.media?.durationSeconds?.let { (it * 1000).toLong() } ?: 0
        else -> castSession?.remoteMediaClient?.mediaInfo?.streamDuration ?: 0
    }

    fun updateQueueItems(items: List<MediaQueueItem>? = null) {
        _queueItems.value = items ?: currentQueueItems()
    }

    private fun currentQueueItems(): List<MediaQueueItem> =
        remoteClient()?.let(GoogleCastQueueTracker::items).orEmpty()

    // The cast controls screen has its own manager that never saw the session start, so the
    // session is also taken from the cast context.
    private fun remoteClient(): RemoteMediaClient? {
        val session = castSession
            ?: runCatching { CastContext.getSharedInstance(context.applicationContext).sessionManager }
                .getOrNull()?.currentCastSession
        return session?.remoteMediaClient
    }

    private val remoteMediaCallback = object : RemoteMediaClient.Callback() {
        override fun onStatusUpdated() {
            updateRemotePlayerStatus()
            updateCurrentMedia()
            updateQueueItems()
            observedMediaClient?.let(lastSeenQueue::see)
        }

        override fun onMetadataUpdated() {
            updateCurrentMedia()
            updateQueueItems()
            observedMediaClient?.let(lastSeenQueue::see)
        }

        override fun onQueueStatusUpdated() {
            updateQueueItems()
        }

        override fun onPreloadStatusUpdated() {
            updateQueueItems()
        }
    }

    private fun updateRemotePlayerStatus() {
        remotePlayerStatus.value = observedMediaClient?.let { RemotePlayerStatus(it.playerState, it.idleReason) }
    }

    private fun observeMediaClient(client: RemoteMediaClient?) {
        observedMediaClient?.let { previous ->
            previous.unregisterCallback(remoteMediaCallback)
            previous.mediaQueue.unregisterCallback(queueCallback)
        }
        observedMediaClient = client
        updateRemotePlayerStatus()
        if (client != null) {
            client.registerCallback(remoteMediaCallback)
            followQueue(client)
            lastSeenQueue.see(client)
        }
    }

    private val queueCallback = object : MediaQueue.Callback() {
        override fun mediaQueueChanged() {
            updateQueueItems()
        }

        override fun itemsUpdatedAtIndexes(indexes: IntArray) {
            updateQueueItems()
        }
    }

    private fun followQueue(client: RemoteMediaClient) {
        client.mediaQueue.unregisterCallback(queueCallback)
        client.mediaQueue.registerCallback(queueCallback)
    }

    fun reset() {
        mediaQueue.clear()
        clearGoogleCastQueue()
        lastSeenQueue.clear()
        _queueItems.value = emptyList()
        _isLoading.value = false
        _castState.value = CastState.DISCONNECTED
        castProgressJob?.cancel()
        observeMediaClient(null)
        castSession = null
    }

    fun reconnect() {
        if (backend == CastBackend.DIRECT) {
            if (isSessionConnected() && _castState.value != CastState.CONNECTED) onDirectConnected()
            return
        }
        if (!isCastApiAvailable) return
        try {
            castContext = CastContext.getSharedInstance(context.applicationContext)
            castSession = castContext?.sessionManager?.currentCastSession
            if (castSession?.isConnected == true) {
                updateCastState(CastState.CONNECTED)
                startTrackingCastProgress()
                updateQueueItems()
                updateCurrentMedia()
                castSession?.let(::sendOncePerSession)
                observeMediaClient(castSession?.remoteMediaClient)
            }
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
        }
    }

    fun startDeviceDiscovery() {
        if (backend == CastBackend.DIRECT) {
            directController?.startDiscovery()
            return
        }
        acquireMulticastLock()
        discoveryRetryJob?.cancel()

        try {
            if (castContext == null) {
                android.util.Log.d("CastDebug", "castContext is null, calling initializeCast()")
                initializeCast()
            }
            val currentCastContext = castContext ?: CastContext.getSharedInstance(context.applicationContext)
            castContext = currentCastContext
            android.util.Log.d("CastDebug", "castContext ready: $currentCastContext")

            val currentSession = currentCastContext.sessionManager.currentCastSession
            android.util.Log.d("CastDebug", "currentSession: $currentSession")
            val selector = castRouteSelector
            android.util.Log.d("CastDebug", "selector built: $selector")

            mediaRouterCallback?.let {
                mediaRouter.removeCallback(it)
                mediaRouterCallback = null
            }

            mediaRouterCallback = object : androidx.mediarouter.media.MediaRouter.Callback() {
                override fun onRouteAdded(
                    router: androidx.mediarouter.media.MediaRouter,
                    route: androidx.mediarouter.media.MediaRouter.RouteInfo,
                ) {
                    android.util.Log.d("CastDebug", "onRouteAdded: ${route.name} id=${route.id}")
                    updateDevicesList(currentCastContext.sessionManager.currentCastSession)
                }

                override fun onRouteRemoved(
                    router: androidx.mediarouter.media.MediaRouter,
                    route: androidx.mediarouter.media.MediaRouter.RouteInfo,
                ) {
                    android.util.Log.d("CastDebug", "onRouteRemoved: ${route.name}")
                    updateDevicesList(currentCastContext.sessionManager.currentCastSession)
                }

                override fun onRouteChanged(
                    router: androidx.mediarouter.media.MediaRouter,
                    route: androidx.mediarouter.media.MediaRouter.RouteInfo,
                ) {
                    android.util.Log.d("CastDebug", "onRouteChanged: ${route.name}")
                    updateDevicesList(currentCastContext.sessionManager.currentCastSession)
                }

                override fun onRouteSelected(
                    router: androidx.mediarouter.media.MediaRouter,
                    route: androidx.mediarouter.media.MediaRouter.RouteInfo,
                    reason: Int,
                ) {
                    android.util.Log.d("CastDebug", "onRouteSelected: ${route.name}")
                    updateDevicesList(currentCastContext.sessionManager.currentCastSession)
                }

                override fun onRouteUnselected(
                    router: androidx.mediarouter.media.MediaRouter,
                    route: androidx.mediarouter.media.MediaRouter.RouteInfo,
                    reason: Int,
                ) {
                    android.util.Log.d("CastDebug", "onRouteUnselected: ${route.name}")
                    updateDevicesList(currentCastContext.sessionManager.currentCastSession)
                }
            }.also { callback ->
                mediaRouter.addCallback(
                    selector,
                    callback,
                    androidx.mediarouter.media.MediaRouter.CALLBACK_FLAG_PERFORM_ACTIVE_SCAN or
                        androidx.mediarouter.media.MediaRouter.CALLBACK_FLAG_REQUEST_DISCOVERY,
                )
            }
            android.util.Log.d("CastDebug", "MediaRouter callback registered, routes: ${mediaRouter.routes.size}")
            mediaRouter.routes.forEach { route ->
                android.util.Log.d(
                    "CastDebug",
                    "  route: name=${route.name}, id=${route.id}, isDefault=${route.isDefault}",
                )
            }

            updateDevicesList(currentSession)

            // Periodically check for routes while discovery is active (e.g. 10 times every 1.5s)
            googleScanning.value = true
            discoveryRetryJob = activity.lifecycleScope.launch {
                repeat(15) {
                    delay(1500)
                    android.util.Log.d(
                        "CastDebug",
                        "Periodic discovery check (#$it), total routes=${mediaRouter.routes.size}",
                    )
                    updateDevicesList(castContext?.sessionManager?.currentCastSession)
                }
            }.also { job -> job.invokeOnCompletion { googleScanning.value = false } }
        } catch (e: Exception) {
            googleScanning.value = false
            android.util.Log.e("CastDebug", "startDeviceDiscovery FAILED", e)
            logcat(LogPriority.ERROR) { "Error in startDeviceDiscovery: ${e.message}" }
            if (_castState.value != CastState.CONNECTED) {
                _castState.value = CastState.DISCONNECTED
            }
        }
    }

    private fun updateDevicesList(currentSession: CastSession?) {
        // A session that is still starting already reports its device and a selected route.
        val connectedSession = currentSession?.takeIf { it.isConnected }
        val connectedDeviceId = connectedSession?.castDevice?.deviceId

        // The same TV can come through several routes, and other media routes (Bluetooth, screen mirroring)
        // are not cast receivers: keep one Cast route per device, the selected or enabled one first.
        val newDevices = mediaRouter.routes
            .filter { route ->
                !route.isDefault && !route.isDefaultOrBluetooth && route.matchesSelector(castRouteSelector)
            }
            .sortedByDescending { route -> route.isSelected || route.isEnabled }
            .distinctBy { route ->
                com.google.android.gms.cast.CastDevice.getFromBundle(route.extras)?.deviceId ?: route.name
            }
            .map { route ->
                val routeDeviceId = com.google.android.gms.cast.CastDevice.getFromBundle(route.extras)?.deviceId
                val isConnected = connectedSession != null &&
                    (routeDeviceId == connectedDeviceId || route.id == connectedDeviceId || route.isSelected)
                CastDevice(
                    id = route.id,
                    name = route.name,
                    isConnected = isConnected,
                    isSelected = isConnected || route.isSelected,
                    model = com.google.android.gms.cast.CastDevice.getFromBundle(route.extras)?.modelName,
                )
            }
            .distinctBy { it.id }

        android.util.Log.d(
            "CastDebug",
            "updateDevicesList: found ${newDevices.size} devices (${newDevices.map {
                it.name
            }})",
        )

        val sessionConnected = connectedSession != null || castSession?.isConnected == true
        if (_availableDevices.value != newDevices) {
            _availableDevices.value = newDevices

            when {
                sessionConnected -> _castState.value = CastState.CONNECTED

                // A selected route is not a connection yet: the session listener reports the real one.
                _castState.value == CastState.CONNECTING -> { /* keep waiting */ }

                currentSession?.isConnecting == true -> _castState.value = CastState.CONNECTING

                newDevices.isEmpty() && _castState.value != CastState.DISCONNECTED ->
                    _castState.value = CastState.DISCONNECTED
            }
        }
    }

    private var connectionJob: Job? = null

    fun connectToDevice(deviceId: String) {
        if (backend == CastBackend.DIRECT) return connectDirect(deviceId)
        try {
            val route = mediaRouter.routes.find { it.id == deviceId } ?: return
            if (route.id == castSession?.castDevice?.deviceId && castSession?.isConnected == true) return

            _availableDevices.value = _availableDevices.value.map { device ->
                device.copy(isSelected = device.id == deviceId)
            }

            connectionJob?.cancel()
            connectionJob = activity.lifecycleScope.launch {
                try {
                    _castState.value = CastState.CONNECTING
                    castContext?.sessionManager?.endStaleSession()
                    mediaRouter.selectRoute(route)

                    var attempts = 0
                    while (attempts < CONNECT_ATTEMPTS) {
                        delay(500)
                        val session = castContext?.sessionManager?.currentCastSession
                        if (session?.isConnected == true) {
                            // The session listener may have missed it; this also sends the video.
                            if (castSession !== session) onSessionConnected(session)
                            _castState.value = CastState.CONNECTED
                            return@launch
                        }
                        if (_castState.value == CastState.DISCONNECTED) {
                            return@launch
                        }
                        attempts++
                    }

                    // A receiver app that is slow to start still finishes connecting; the listener
                    // then marks the session as connected.
                    if (castContext?.sessionManager?.currentCastSession?.isConnecting != true) {
                        _castState.value = CastState.DISCONNECTED
                        showConnectionErrorToast()
                    }
                } catch (e: Exception) {
                    _availableDevices.value = _availableDevices.value.map { device ->
                        device.copy(isSelected = device.isConnected)
                    }
                    logcat(LogPriority.ERROR) { "Error connecting to device: ${e.message}" }
                    _castState.value = CastState.DISCONNECTED
                    showConnectionErrorToast()
                }
            }
        } catch (e: Exception) {
            _availableDevices.value = _availableDevices.value.map { device ->
                device.copy(isSelected = device.isConnected)
            }
            logcat(LogPriority.ERROR) { "Error in connectToDevice: ${e.message}" }
            _castState.value = CastState.DISCONNECTED
            showConnectionErrorToast()
        }
    }

    private fun showConnectionErrorToast() {
        activity.runOnUiThread {
            Toast.makeText(
                context,
                context.stringResource(TLMR.strings.cast_connection_error),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun stop() {
        if (backend == CastBackend.DIRECT) {
            directCommand { it.stopMedia() }
        } else {
            castSession?.remoteMediaClient?.stop()
        }
        _isPlaying.value = false
    }

    fun togglePlayPause() {
        if (backend == CastBackend.DIRECT) {
            val playing = directController?.state?.value?.isPlaying == true
            val stopped = directController?.stoppedAtSeconds?.value != null
            directCommand {
                when {
                    playing -> it.pause()
                    stopped -> directController?.resumeStopped()
                    else -> it.play()
                }
            }
            return
        }
        castSession?.remoteMediaClient?.let { client -> if (client.isPlaying) client.pause() else client.play() }
    }

    override fun seekTo(positionSeconds: Double) {
        if (backend == CastBackend.DIRECT) {
            directCommand { it.seek(positionSeconds) }
            return
        }
        castSession?.remoteMediaClient?.seek(
            MediaSeekOptions.Builder().setPosition((positionSeconds * 1000).toLong()).build(),
        )
    }

    fun setVolume(volume: Float) {
        if (backend == CastBackend.DIRECT) {
            _volume.value = volume.coerceIn(0f, 1f)
            directCommand { it.setVolume(volume.toDouble()) }
            return
        }
        try {
            castSession?.let { session ->
                val newVolume = volume.coerceIn(0f, 1f)
                session.volume = newVolume.toDouble()
                _volume.value = newVolume
            }
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
        }
    }

    private fun updateCurrentMedia() {
        castSession?.remoteMediaClient?.let { client ->
            val mediaInfo = client.mediaInfo
            val metadata = mediaInfo?.metadata

            _currentMedia.value = CastMedia(
                title = metadata?.getString(MediaMetadata.KEY_TITLE)
                    ?: viewModel?.mediaTitle?.value ?: "",
                subtitle = metadata?.getString(MediaMetadata.KEY_SUBTITLE)
                    ?: viewModel?.currentEpisode?.value?.name ?: "",
                thumbnail = metadata?.images?.firstOrNull()?.url?.toString()
                    ?: viewModel?.currentAnime?.value?.thumbnailUrl,
            )
            _isPlaying.value = !client.isPaused
            _volume.value = castSession?.volume?.toFloat() ?: 1f
        }
    }

    fun seekRelative(offset: Int) {
        if (backend == CastBackend.DIRECT) {
            val durationMs = ((directController?.state?.value?.media?.durationSeconds ?: 0.0) * 1000).toLong()
            return seekTo(relativeSeekTarget(getCurrentCastPosition(), offset * 1000L, durationMs) / 1000.0)
        }
        castSession?.remoteMediaClient?.seekBy(offset * 1000L)
    }

    fun nextVideo() {
        if (backend == CastBackend.DIRECT) return directCommand { directController?.skipToNext() }
        jumpToNeighbor(offset = 1)
    }

    fun previousVideo() {
        if (backend == CastBackend.DIRECT) return directCommand { directController?.skipToPrevious() }
        jumpToNeighbor(offset = -1)
    }

    private fun jumpToNeighbor(offset: Int) {
        logcat(LogPriority.INFO) { "Previous or next button: $offset" }
        val stopped = GoogleCastStoppedQueue.stopped.value
        val neighborId = if (stopped != null) {
            stopped.neighborOfCurrent(offset)
        } else {
            val client = remoteClient() ?: return
            updateQueueItems()
            GoogleCastQueueTracker.neighborOf(GoogleCastQueueTracker.currentItemId(client), offset)
        }
        neighborId?.let(::jumpToQueueItem)
    }

    fun endSession() {
        if (backend == CastBackend.DIRECT) {
            directController?.endSession()
            return
        }
        val mSessionManager = castContext!!.sessionManager
        mSessionManager.endCurrentSession(true)
        reset()
        _castState.value = CastState.DISCONNECTED
    }

    private var lastAppliedSettings: SubtitleSettings? = null
    private var subtitleSettingsJob: Job? = null

    fun applySubtitleSettings(settings: SubtitleSettings) {
        subtitleSettingsJob?.cancel()
        if (lastAppliedSettings == settings) {
            logcat(LogPriority.INFO) { "Subtitle settings unchanged, skipping update" }
            return
        }
        lastAppliedSettings = settings

        if (backend == CastBackend.DIRECT) {
            subtitlePreferences.saveTextTrackStyle(settings)
            val activeTracks = directController?.state?.value?.media?.activeTrackIds.orEmpty()
            directCommand { it.setTextTracks(settings.toDirectTextStyle(), activeTracks) }
            return
        }

        subtitleSettingsJob = activity.lifecycleScope.launch {
            try {
                val session = castSession ?: run {
                    castContext?.sessionManager?.currentCastSession?.also {
                        castSession = it
                    } ?: run {
                        logcat(LogPriority.ERROR) { "No active cast session found" }
                        null
                    }
                } ?: run {
                    logcat(LogPriority.ERROR) { "Failed to get cast session" }
                    return@launch
                }

                val client = session.remoteMediaClient ?: run {
                    logcat(LogPriority.ERROR) { "No remote media client available" }
                    return@launch
                }
                if (!client.hasMediaSession()) {
                    logcat(LogPriority.ERROR) { "No active media session found" }
                    return@launch
                }

                subtitlePreferences.saveTextTrackStyle(settings)

                val textTrackStyle = TextTrackStyle().apply {
                    fontScale = settings.fontSize.value / 20f
                    foregroundColor = settings.textColor.toArgb()
                    backgroundColor = settings.backgroundColor.toArgb()
                    windowColor = android.graphics.Color.TRANSPARENT

                    if (settings.shadowRadius.value > 0) {
                        edgeColor = android.graphics.Color.BLACK
                        edgeType = when {
                            settings.shadowRadius.value <= 3 -> TextTrackStyle.EDGE_TYPE_DEPRESSED
                            settings.shadowRadius.value <= 6 -> TextTrackStyle.EDGE_TYPE_DROP_SHADOW
                            else -> TextTrackStyle.EDGE_TYPE_OUTLINE
                        }
                    } else {
                        edgeType = TextTrackStyle.EDGE_TYPE_NONE
                    }

                    when (settings.fontFamily) {
                        FontFamily.Default -> setFontFamily("SANS_SERIF")
                        FontFamily.SansSerif -> setFontFamily("SANS_SERIF")
                        FontFamily.Serif -> setFontFamily("SERIF")
                        FontFamily.Monospace -> setFontFamily("MONOSPACE")
                        FontFamily.Cursive -> setFontFamily("CURSIVE")
                        else -> setFontFamily("SANS_SERIF")
                    }

                    fontStyle = TextTrackStyle.FONT_STYLE_NORMAL
                    fontGenericFamily = when (settings.fontFamily) {
                        FontFamily.SansSerif -> TextTrackStyle.FONT_FAMILY_SANS_SERIF
                        FontFamily.Serif -> TextTrackStyle.FONT_FAMILY_SERIF
                        FontFamily.Monospace -> TextTrackStyle.FONT_FAMILY_MONOSPACED_SANS_SERIF
                        FontFamily.Cursive -> TextTrackStyle.FONT_FAMILY_CURSIVE
                        else -> TextTrackStyle.FONT_FAMILY_SANS_SERIF
                    }

                    if (settings.borderStyle != BorderStyle.NONE) {
                        edgeType = when (settings.borderStyle) {
                            BorderStyle.OUTLINE -> TextTrackStyle.EDGE_TYPE_OUTLINE
                            BorderStyle.DROP_SHADOW -> TextTrackStyle.EDGE_TYPE_DROP_SHADOW
                            BorderStyle.RAISED -> TextTrackStyle.EDGE_TYPE_RAISED
                            BorderStyle.DEPRESSED -> TextTrackStyle.EDGE_TYPE_DEPRESSED
                        }
                    }
                }

                val wasPlaying = client.isPlaying
                val activeTrackIds = client.mediaStatus?.activeTrackIds ?: longArrayOf()

                val styleApplied = suspendCancellableCoroutine<Boolean> { continuation ->
                    val task = client.setTextTrackStyle(textTrackStyle)
                    task.setResultCallback { result ->
                        if (continuation.isActive) {
                            val success = result.status.isSuccess
                            continuation.resume(success)
                        }
                    }
                    continuation.invokeOnCancellation {
                        task.cancel()
                    }
                }

                if (!styleApplied) {
                    logcat(LogPriority.ERROR) { "Failed to apply text track style" }
                    return@launch
                }

                if (activeTrackIds.isNotEmpty()) {
                    val tracksDisabled = suspendCancellableCoroutine<Boolean> { continuation ->
                        val task = client.setActiveMediaTracks(longArrayOf())
                        task.setResultCallback { result ->
                            if (continuation.isActive) {
                                val success = result.status.isSuccess
                                continuation.resume(success)
                            }
                        }
                        continuation.invokeOnCancellation {
                            task.cancel()
                        }
                    }

                    if (!tracksDisabled) {
                        logcat(LogPriority.ERROR) { "Failed to disable tracks" }
                    } else {
                        delay(500)
                        val tracksEnabled = suspendCancellableCoroutine<Boolean> { continuation ->
                            val task = client.setActiveMediaTracks(activeTrackIds)
                            task.setResultCallback { result ->
                                if (continuation.isActive) {
                                    val success = result.status.isSuccess
                                    continuation.resume(success)
                                }
                            }
                            continuation.invokeOnCancellation {
                                task.cancel()
                            }
                        }

                        if (!tracksEnabled) {
                            logcat(LogPriority.ERROR) { "Failed to re-enable tracks" }
                        } else if (wasPlaying) {
                            delay(100)
                            client.play()
                            logcat(LogPriority.INFO) { "Playback resumed" }
                        }
                    }
                } else {
                    logcat(LogPriority.INFO) { "No active tracks found, skipping refresh" }
                }
            } catch (e: Exception) {
                logcat(LogPriority.ERROR) { "Error applying subtitle settings: ${e.message}" }
                e.printStackTrace()
            } finally {
                subtitleSettingsJob = null
            }
        }
    }

    // region Direct (Play-services-free) backend

    private var reportedReceiverError: Int? = null

    private fun observeDirectSession() {
        val controller = directController ?: return
        val devicesFlow = combine(controller.devices, controller.device, controller.state) { devices, current, state ->
            val connectedId = current?.id?.takeIf { state?.phase == DirectCastState.Phase.CONNECTED }
            val all = if (current != null && devices.none { it.id == current.id }) devices + current else devices
            all.map { device ->
                CastDevice(
                    id = device.id,
                    name = device.name,
                    isConnected = device.id == connectedId,
                    isSelected = device.id == current?.id,
                    model = device.model,
                )
            }
        }.onEach { _availableDevices.value = it }

        val stateFlow = controller.state.onEach { state ->
            val connected = state?.phase == DirectCastState.Phase.CONNECTED
            when {
                connected && _castState.value != CastState.CONNECTED -> onDirectConnected()
                !connected && _castState.value == CastState.CONNECTED -> onSessionEnded()
            }
            if (state != null) onDirectStatus(state)
        }

        directSessionJob = activity.lifecycleScope.launch {
            devicesFlow.launchIn(this)
            stateFlow.launchIn(this)
        }
    }

    private fun onDirectConnected() {
        CastProgressSync.start(activity)
        updateCastState(CastState.CONNECTED)
        startTrackingCastProgress()
        // A session we just started has nothing loaded: send what the player shows now, unless it is to
        // continue what an earlier one was playing.
        val controller = directController ?: return
        if (controller.state.value?.media == null && !controller.isResuming) loadRemoteMedia()
    }

    private fun onDirectStatus(state: DirectCastState) {
        val media = state.media
        _isPlaying.value = state.isPlaying
        state.volumeLevel?.let { _volume.value = it.toFloat() }
        _currentMedia.value = CastMedia(
            title = media?.title ?: viewModel?.currentAnime?.value?.title.orEmpty(),
            subtitle = media?.subtitle ?: viewModel?.currentEpisode?.value?.name.orEmpty(),
            thumbnail = media?.imageUrl ?: viewModel?.currentAnime?.value?.thumbnailUrl,
        )
        if (media?.idleReason == "ERROR" && reportedReceiverError != media.mediaSessionId) {
            reportedReceiverError = media.mediaSessionId
            showLoadErrorToast()
        }
    }

    /** A new connection starts at 1x unless the user keeps the cast speed between connections. */
    fun startCastSpeedOver() = CastPlaybackSpeed(playerPreferences).startOver()

    private fun connectDirect(deviceId: String) {
        val controller = directController ?: return
        val device = controller.devices.value.firstOrNull { it.id == deviceId } ?: return
        if (controller.device.value?.id == deviceId && isSessionConnected()) return
        connectionJob?.cancel()
        connectionJob = activity.lifecycleScope.launch {
            _castState.value = CastState.CONNECTING
            try {
                // The player sends its own video; anywhere else the lost one continues on the picked device.
                if (viewModel == null && controller.interrupted.value != null) {
                    controller.resumeOn(device)
                } else {
                    startCastSpeedOver()
                    controller.connect(device)
                }
            } catch (e: Exception) {
                // Cancelled because another device was picked: that attempt owns the state now.
                if (e is CancellationException) throw e
                logcat(LogPriority.ERROR, e) { "Direct cast: could not connect to ${device.name} (${device.host})" }
                _castState.value = CastState.DISCONNECTED
                showConnectionErrorToast()
            }
        }
    }

    /** Adds a receiver by IP for networks where discovery finds nothing. Returns false if none answered. */
    suspend fun addDeviceByIp(host: String): Boolean = directController?.addDeviceByIp(host) != null

    /** [loadRemoteMedia] for the direct backend: the same media, sent over our own CastV2 session. */
    private fun loadDirectMedia(video: Video?, openControls: Boolean) {
        val controller = directController?.takeIf { it.session.value != null } ?: return
        val builder = mediaBuilder ?: return
        val viewModel = viewModel ?: return
        if (isLoadingMedia) return
        isLoadingMedia = true
        _isLoading.value = true
        activity.lifecycleScope.launch {
            try {
                val castVideo = video ?: withTimeoutOrNull(VIDEO_WAIT) {
                    viewModel.currentVideo.filterNotNull().first()
                }
                if (castVideo == null) {
                    showLoadErrorToast()
                    return@launch
                }
                val mediaInfo = withTimeoutOrNull(VIDEO_WAIT) { builder.buildMediaInfo(castVideo, castEpisodeInfo()) }
                if (mediaInfo == null) {
                    showLoadErrorToast()
                    return@launch
                }
                val loadRequest = MediaLoadRequestData.Builder()
                    .setMediaInfo(mediaInfo)
                    .setAutoplay(true)
                    .setCurrentTime(castStartPositionMs())
                    .setPlaybackRate(playerPreferences.castPlaybackSpeed().get().toDouble())
                    .build()
                controller.play(loadRequest.toJson().toString())
                // The phone's player is paused while casting, so the cast controls take its place.
                if (openControls) DirectCastActivity.open(activity)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logcat(LogPriority.ERROR, e) { "Direct cast: load failed" }
                showToast(context.stringResource(TLMR.strings.cast_receiver_error, e.message.orEmpty()))
            } finally {
                isLoadingMedia = false
                _isLoading.value = false
            }
        }
    }

    private fun directCommand(command: suspend (DirectCastSession) -> Unit) {
        val session = directController?.session?.value ?: return
        activity.lifecycleScope.launch {
            try {
                command(session)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logcat(LogPriority.WARN, e) { "Direct cast command failed" }
            }
        }
    }

    // endregion

    /** The cast subtitle settings as the receiver's text track style, mapped like the Google Cast path. */
    private fun SubtitleSettings.toDirectTextStyle(): CastV2Protocol.TextStyle {
        val edgeType = when (borderStyle) {
            BorderStyle.OUTLINE -> CastV2Protocol.TextStyle.EdgeType.OUTLINE

            BorderStyle.DROP_SHADOW -> CastV2Protocol.TextStyle.EdgeType.DROP_SHADOW

            BorderStyle.RAISED -> CastV2Protocol.TextStyle.EdgeType.RAISED

            BorderStyle.DEPRESSED -> CastV2Protocol.TextStyle.EdgeType.DEPRESSED

            BorderStyle.NONE -> when {
                shadowRadius.value <= 0 -> CastV2Protocol.TextStyle.EdgeType.NONE
                shadowRadius.value <= 3 -> CastV2Protocol.TextStyle.EdgeType.DEPRESSED
                shadowRadius.value <= 6 -> CastV2Protocol.TextStyle.EdgeType.DROP_SHADOW
                else -> CastV2Protocol.TextStyle.EdgeType.OUTLINE
            }
        }
        return CastV2Protocol.TextStyle(
            fontScale = fontSize.value / 20f,
            foregroundColor = textColor.toArgb(),
            backgroundColor = backgroundColor.toArgb(),
            edgeType = edgeType,
            edgeColor = android.graphics.Color.BLACK,
            fontGenericFamily = when (fontFamily) {
                FontFamily.Serif -> CastV2Protocol.TextStyle.FontFamily.SERIF
                FontFamily.Monospace -> CastV2Protocol.TextStyle.FontFamily.MONOSPACED_SANS_SERIF
                FontFamily.Cursive -> CastV2Protocol.TextStyle.FontFamily.CURSIVE
                else -> CastV2Protocol.TextStyle.FontFamily.SANS_SERIF
            },
        )
    }

    private fun showToast(message: String) {
        activity.runOnUiThread { Toast.makeText(context, message, Toast.LENGTH_LONG).show() }
    }

    fun getDefaultSubtitleSettings(): SubtitleSettings {
        return SubtitleSettings(
            fontSize = subtitlePreferences.fontSize().get().sp,
            textColor = Color(subtitlePreferences.textColor().get()),
            backgroundColor = Color(subtitlePreferences.backgroundColor().get()),
            shadowRadius = subtitlePreferences.shadowRadius().get().dp,
            fontFamily = subtitlePreferences.getFontFamily(),
            borderStyle = subtitlePreferences.getBorderStyle(),
        )
    }
}
