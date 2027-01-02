package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import androidx.annotation.MainThread
import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastState
import eu.kanade.tachiyomi.util.LocalHttpServerService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import logcat.LogPriority
import mihon.app.di.appGraph
import org.json.JSONObject
import tachiyomi.core.common.util.system.logcat

/**
 * Saves the progress of the episode playing on a cast device into the library, whichever screen
 * sent it and even after the player is closed, and handles it as watched (see [CastWatchedEpisode])
 * past the player's progress setting or when the receiver plays it to the end. Episodes are
 * recognized by the id put in the media with [episodeData]. It follows Google Cast sessions and the
 * direct backend's session alike.
 */
object CastProgressSync {

    private const val EPISODE_ID = "episodeId"
    private const val SOURCE_ID = "sourceId"
    private const val GOOGLE_CAST_REPORT_MS = 1_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false
    private var trackedSession: CastSession? = null
    private var trackedClient: RemoteMediaClient? = null
    private var progressListener: RemoteMediaClient.ProgressListener? = null
    private var statusCallback: RemoteMediaClient.Callback? = null
    private var googleCastPosition: CastPosition? = null
    private var directPosition: CastPosition? = null
    private var speedCallback: RemoteMediaClient.Callback? = null

    // The device may vanish without a last status (TV turned off, app closed on it), so the newest
    // position it reported is kept apart from what was written, to save it when the media is lost.
    private val positionLock = Any()

    private var lastSeen: CastPosition? = null
    private var lastSaved: CastPosition? = null
    private var lastSavedAtMs = 0L
    private var serverRetry: GoogleCastServerRetry? = null
    private var itemLog: RemoteMediaClient.Callback? = null

    /** Custom data that identifies [episodeId] of [sourceId] in the media sent to the device. */
    fun episodeData(episodeId: Long?, sourceId: Long?): JSONObject? = episodeId?.let {
        JSONObject().put(EPISODE_ID, it).apply { sourceId?.let { put(SOURCE_ID, it) } }
    }

    private val _googleEpisodeEnded = MutableSharedFlow<Long>(extraBufferCapacity = 1)

    /**
     * An episode Google Cast played to its end with nothing queued after it. What plays next is up
     * to [CastAutoplay].
     */
    val googleEpisodeEnded: SharedFlow<Long> = _googleEpisodeEnded.asSharedFlow()

    /** The user picks another video of the Google Cast queue, so the current one doesn't end by itself. */
    fun onQueueJump(context: Context) {
        serverRetry?.onJump()
        saveBeforeLeaving(context)
    }

    /** Saves where the current episode is, up to one save interval ahead of what is written, for when the user returns. */
    fun saveBeforeLeaving(context: Context) = persistLastSeen(context.applicationContext)

    fun episodeId(client: RemoteMediaClient): Long? = episodeId(client.mediaInfo?.customData)

    /** [episodeId] from the custom data of media sent through Google Cast. */
    fun episodeId(customData: JSONObject?): Long? = customData?.optLong(EPISODE_ID, -1L)?.takeIf { it > 0 }

    /** [episodeId] from the custom data a direct cast receiver reports. */
    fun episodeId(customData: JsonObject?): Long? = customData.long(EPISODE_ID)?.takeIf { it > 0 }

    private fun JsonObject?.long(key: String): Long? = (this?.get(key) as? JsonPrimitive)?.longOrNull

    /**
     * Where the connected device is in [episodeId] right now, or null when it plays something else
     * or nothing. Sending an episode again starts from here: the saved progress trails it by up to
     * [CastPosition.SAVE_INTERVAL_MS]. Google Cast's session manager only answers on the main thread.
     */
    @MainThread
    fun livePositionMs(context: Context, episodeId: Long): Long? {
        val direct = context.appGraph.directCastController.state.value
        if (direct?.phase == DirectCastState.Phase.CONNECTED) {
            return direct.episodePosition(System.currentTimeMillis())
                ?.takeIf { it.episodeId == episodeId && direct.isPlayingOrPaused }
                ?.progressMs
        }
        val client = runCatching { CastContext.getSharedInstance(context).sessionManager.currentCastSession }
            .getOrNull()?.takeIf { it.isConnected }?.remoteMediaClient ?: return null
        return client.episodePosition()?.takeIf { it.episodeId == episodeId && client.isPlayingOrPaused }?.progressMs
    }

    /**
     * Whether the connected device still sits at the end of [episodeId], with nothing else started,
     * stopped or connected since. A device may drop an ended video from its status.
     */
    @MainThread
    fun isStillEnded(context: Context, episodeId: Long): Boolean {
        val direct = context.appGraph.directCastController
        if (direct.session.value != null) {
            val media = direct.state.value?.media
            return direct.queue.value.current?.episodeId == episodeId &&
                direct.stoppedAtSeconds.value == null &&
                (media == null || media.playerState == CastV2Protocol.PlayerState.IDLE)
        }
        val client = runCatching { CastContext.getSharedInstance(context).sessionManager.currentCastSession }
            .getOrNull()?.takeIf { it.isConnected }?.remoteMediaClient ?: return false
        val playerState = client.mediaStatus?.playerState
        return (playerState == null || playerState == MediaStatus.PLAYER_STATE_IDLE) &&
            (episodeId(client) ?: episodeId) == episodeId
    }

    /**
     * The last position a device reported in [episodeId], which stays after it stopped or
     * disconnected, or null when the last report was of another episode.
     */
    fun lastSeenPositionMs(episodeId: Long): Long? = synchronized(positionLock) {
        lastSeen?.takeIf { it.episodeId == episodeId }?.progressMs
    }

    /**
     * Drops [episodeId]'s last cast position once the phone plays it again, so a later cast starts
     * where the phone is and a save of that position still pending isn't written over the phone's.
     */
    fun forgetLastSeen(episodeId: Long) {
        synchronized(positionLock) {
            EpisodeProgressWrites.shared.onPhoneMoved(episodeId)
            if (lastSeen?.episodeId == episodeId) lastSeen = null
            // Its save may be dropped, so the same position has to be written if the device goes back to it.
            if (lastSaved?.episodeId == episodeId) lastSaved = null
        }
    }

    /**
     * Saves [episodeId] as watched to its end once the device ended it. The device may never have
     * reported a duration, and with it no position; the episode is marked seen all the same.
     */
    suspend fun finish(context: Context, episodeId: Long) {
        val position = synchronized(positionLock) {
            val position = listOf(lastSeen, directPosition, googleCastPosition)
                .firstOrNull { it?.episodeId == episodeId }
            if (lastSeen?.episodeId == episodeId) lastSeen = null
            if (directPosition?.episodeId == episodeId) directPosition = null
            if (googleCastPosition?.episodeId == episodeId) googleCastPosition = null
            position
        }
        val revision = EpisodeProgressWrites.shared.revision(episodeId)
        saveFinished(context, position ?: CastPosition(episodeId, null, 0, 0, revision))
    }

    /** Starts following cast sessions; later calls do nothing. */
    @Synchronized
    fun start(context: Context) {
        if (started) return
        started = true
        val appContext = context.applicationContext
        appContext.appGraph.castAutoplay.start()
        followDirectSession(appContext)
        // Google Cast needs Google Play services, which some devices lack.
        val sessionManager = runCatching { CastContext.getSharedInstance(appContext).sessionManager }.getOrNull()
            ?: return
        sessionManager.addSessionManagerListener(SessionListener(appContext), CastSession::class.java)
        sessionManager.currentCastSession?.let { track(appContext, it) }
    }

    /** The direct backend reports its position with every status; save it at the same pace as Google Cast. */
    private fun followDirectSession(context: Context) {
        val controller = context.appGraph.directCastController
        controller.state.onEach { state -> followDirectReports(context, state) }.launchIn(scope)
        scope.launch {
            controller.state
                .map { it?.phase == DirectCastState.Phase.CONNECTED }
                .distinctUntilChanged()
                .collectLatest { connected ->
                    if (!connected) return@collectLatest
                    try {
                        while (true) {
                            delay(CastPosition.SAVE_INTERVAL_MS)
                            val state = controller.state.value ?: continue
                            followDirectState(context, state)
                        }
                    } finally {
                        // Disconnecting ends the session between two ticks; keep where it was.
                        persistLastSeen(context)
                    }
                }
        }
    }

    private fun followDirectReports(context: Context, state: DirectCastState?) {
        if (state?.phase != DirectCastState.Phase.CONNECTED) return
        val media = state.media ?: return
        if (state.isPlayingOrPaused) {
            state.episodePosition(System.currentTimeMillis())?.let(::noteSeen)
            return
        }
        val stopped = media.playerState == CastV2Protocol.PlayerState.IDLE &&
            media.idleReason != null && media.idleReason != "FINISHED"
        if (stopped) persistLastSeen(context)
    }

    private suspend fun followDirectState(context: Context, state: DirectCastState) {
        val media = state.media ?: return
        if (media.idleReason == "FINISHED") {
            directPosition?.let { saveFinished(context, it) }
            directPosition = null
            forgetLastSeen()
            return
        }
        if (!state.isPlayingOrPaused) return
        val position = state.episodePosition(System.currentTimeMillis()) ?: return
        if (!position.worthSavingAfter(directPosition, state.isPlaying)) return
        directPosition?.takeIf { it.episodeId != position.episodeId && it.nearEnd }
            ?.let { saveFinished(context, it) }
        directPosition = position
        saveNow(context, position)
    }

    private fun DirectCastState.episodePosition(nowMs: Long): CastPosition? {
        val media = media ?: return null
        val episodeId = episodeId(media.customData) ?: return null
        val durationMs = media.durationSeconds?.takeIf { it > 0 }?.let { (it * 1000).toLong() } ?: return null
        val progressMs = (estimatedPositionSeconds(nowMs) * 1000).toLong()
        val sourceId = media.customData.long(SOURCE_ID)
        val revision = EpisodeProgressWrites.shared.revision(episodeId)
        return CastPosition(episodeId, sourceId, progressMs, durationMs, revision)
    }

    private val RemoteMediaClient.isPlayingOrPaused: Boolean
        get() = playerState == MediaStatus.PLAYER_STATE_PLAYING || playerState == MediaStatus.PLAYER_STATE_PAUSED

    private fun RemoteMediaClient.episodePosition(progressMs: Long = approximateStreamPosition): CastPosition? {
        val episodeId = episodeId(this) ?: return null
        val durationMs = streamDuration.takeIf { it > 0 } ?: return null
        val sourceId = mediaInfo?.customData?.optLong(SOURCE_ID, -1L)?.takeIf { it != -1L }
        val revision = EpisodeProgressWrites.shared.revision(episodeId)
        return CastPosition(episodeId, sourceId, progressMs, durationMs, revision)
    }

    /** Saves where a paused Google Cast device is, which the progress ticks skip. */
    private fun saveGoogleCastPause(context: Context, client: RemoteMediaClient) {
        if (client.isPlayingOrPaused) client.episodePosition()?.let(::noteSeen)
        persistLastSeen(context)
    }

    private fun noteSeen(position: CastPosition) = synchronized(positionLock) { lastSeen = position }

    private fun forgetLastSeen() = synchronized(positionLock) { lastSeen = null }

    private suspend fun saveNow(context: Context, position: CastPosition) {
        synchronized(positionLock) {
            lastSaved = position
            lastSavedAtMs = System.currentTimeMillis()
        }
        savePosition(context, position)
    }

    /**
     * Writes the last reported position when the media stops or the device is lost, which no
     * status announces. Nothing is written when it is already what was saved.
     */
    private fun persistLastSeen(context: Context) {
        val position = synchronized(positionLock) {
            val seen = lastSeen ?: return
            if (!seen.worthSavingAfter(lastSaved, playing = false)) return
            lastSaved = seen
            lastSavedAtMs = System.currentTimeMillis()
            seen
        }
        scope.launch { savePosition(context, position) }
    }

    @Synchronized
    private fun track(context: Context, session: CastSession) {
        trackedSession = session
        if (!LocalHttpServerService.running.value) {
            CastProxyService.start(context)
        }
        val client = session.remoteMediaClient ?: return
        if (client == trackedClient) return
        progressListener?.let { trackedClient?.removeProgressListener(it) }
        statusCallback?.let { trackedClient?.unregisterCallback(it) }
        val listener = RemoteMediaClient.ProgressListener { progressMs, durationMs ->
            if (client.isPlaying && durationMs > 0) {
                val position = client.episodePosition(progressMs)?.copy(durationMs = durationMs)
                    ?: return@ProgressListener
                noteSeen(position)
                // A queue moves on to its next item without reporting that the last one finished.
                googleCastPosition?.takeIf { it.episodeId != position.episodeId && it.nearEnd }
                    ?.let { scope.launch { saveFinished(context, it) } }
                googleCastPosition = position
                val (saved, savedAtMs) = synchronized(positionLock) { lastSaved to lastSavedAtMs }
                if (position.saveDue(saved, savedAtMs, System.currentTimeMillis())) {
                    scope.launch { saveNow(context, position) }
                }
            }
        }
        val callback = object : RemoteMediaClient.Callback() {
            override fun onStatusUpdated() {
                val status = client.mediaStatus ?: return
                if (status.playerState == MediaStatus.PLAYER_STATE_PAUSED) saveGoogleCastPause(context, client)
                if (status.playerState != MediaStatus.PLAYER_STATE_IDLE) return
                if (status.idleReason == MediaStatus.IDLE_REASON_NONE) return
                if (status.idleReason != MediaStatus.IDLE_REASON_FINISHED) {
                    persistLastSeen(context)
                    return
                }
                val position = googleCastPosition
                val episodeId = position?.episodeId ?: episodeId(client) ?: return
                googleCastPosition = null
                forgetLastSeen()
                val queueGoesOn = status.loadingItemId != MediaQueueItem.INVALID_ITEM_ID
                scope.launch {
                    position?.let { saveFinished(context, it) }
                    if (!queueGoesOn) _googleEpisodeEnded.emit(episodeId)
                }
            }
        }
        client.addProgressListener(listener, GOOGLE_CAST_REPORT_MS)
        client.registerCallback(callback)
        followSpeed(context, client)
        serverRetry?.let { trackedClient?.unregisterCallback(it) }
        serverRetry = GoogleCastServerRetry(context, client, scope).also(client::registerCallback)
        itemLog?.let { trackedClient?.unregisterCallback(it) }
        itemLog = GoogleCastItemLog(client).also(client::registerCallback)
        trackedClient = client
        progressListener = listener
        statusCallback = callback
    }

    private fun followSpeed(context: Context, client: RemoteMediaClient) {
        speedCallback?.let { trackedClient?.unregisterCallback(it) }
        val speed = CastPlaybackSpeed(context.appGraph.playerPreferences)
        val callback = object : RemoteMediaClient.Callback() {
            override fun onStatusUpdated() = speed.onStatusUpdated(client, scope)
        }
        client.registerCallback(callback)
        speedCallback = callback
    }

    // The session's client is gone with it; the LAN servers stay up if another session took over.
    @Synchronized
    private fun onGoogleSessionEnded(context: Context, session: CastSession, keepsLinks: Boolean) {
        persistLastSeen(context)
        val activeOtherGoogleSession = runCatching {
            CastContext.getSharedInstance(context).sessionManager.currentCastSession
        }.getOrNull()?.let { it !== session && (it.isConnected || it.isConnecting) } == true
        if (trackedSession === session || (trackedSession == null && !activeOtherGoogleSession)) {
            progressListener?.let { trackedClient?.removeProgressListener(it) }
            statusCallback?.let { trackedClient?.unregisterCallback(it) }
            speedCallback?.let { trackedClient?.unregisterCallback(it) }
            serverRetry?.let { trackedClient?.unregisterCallback(it) }
            serverRetry = null
            itemLog?.let { trackedClient?.unregisterCallback(it) }
            itemLog = null
            trackedSession = null
            trackedClient = null
            progressListener = null
            statusCallback = null
            speedCallback = null
            googleCastPosition = null
        }
        val directSessionActive = context.appGraph.directCastController.session.value != null
        if (!keepsLinks &&
            shouldStopCastProxy(activeOtherGoogleSession, staleCastSessions.isEnding(session), directSessionActive)
        ) {
            CastVideoUrl.stop(context)
        }
    }

    internal fun shouldStopCastProxy(
        activeOtherGoogleSession: Boolean,
        staleEnding: Boolean,
        directSessionActive: Boolean,
    ): Boolean = !activeOtherGoogleSession && !staleEnding && !directSessionActive

    private suspend fun savePosition(context: Context, position: CastPosition) {
        save(context, position, finished = false)
    }

    private suspend fun saveFinished(context: Context, position: CastPosition) {
        save(context, position, finished = true)
    }

    private suspend fun save(context: Context, position: CastPosition, finished: Boolean) {
        try {
            CastWatchedEpisode(context).save(
                episodeId = position.episodeId,
                sourceId = position.sourceId,
                progressMs = position.progressMs,
                durationMs = position.durationMs,
                revision = position.revision,
                finished = finished,
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            // One failed write must not stop following the session.
            logcat(LogPriority.ERROR, e) { "Cast: could not save the progress of episode ${position.episodeId}" }
        }
    }

    private class SessionListener(private val context: Context) : SessionManagerListener<CastSession> {
        private var endingByUser: CastSession? = null

        override fun onSessionStarted(session: CastSession, sessionId: String) = track(context, session)

        // The framework can get a lost device back while no screen is visible to answer for it.
        override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) {
            track(context, session)
            if (GoogleCastStoppedQueue.lostDevice.value != null) GoogleCastReconnection.resume(context, session)
        }

        override fun onSessionStarting(session: CastSession) = Unit
        override fun onSessionStartFailed(session: CastSession, error: Int) = Unit
        override fun onSessionEnding(session: CastSession) {
            endingByUser = session
            persistLastSeen(context)
        }

        // The links of a dropped session are kept for reconnecting; CastProxyService stops them once idle.
        override fun onSessionEnded(session: CastSession, error: Int) {
            val dropped = error != 0 || endingByUser !== session
            endingByUser = null
            val keepsLinks = dropped && context.appGraph.playerPreferences.castKeepQueueOnDrop().get()
            onGoogleSessionEnded(context, session, keepsLinks)
        }
        override fun onSessionResuming(session: CastSession, sessionId: String) = Unit
        override fun onSessionResumeFailed(session: CastSession, error: Int) = Unit
        override fun onSessionSuspended(session: CastSession, reason: Int) = persistLastSeen(context)
    }
}
