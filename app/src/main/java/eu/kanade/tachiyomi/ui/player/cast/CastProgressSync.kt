package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import androidx.annotation.MainThread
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
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    private const val INTERVAL_MS = CastPosition.SAVE_INTERVAL_MS

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false
    private var trackedSession: CastSession? = null
    private var trackedClient: RemoteMediaClient? = null
    private var progressListener: RemoteMediaClient.ProgressListener? = null
    private var statusCallback: RemoteMediaClient.Callback? = null
    private var googleCastPosition: CastPosition? = null
    private var directPosition: CastPosition? = null
    private var speedCallback: RemoteMediaClient.Callback? = null
    private var serverRetry: RemoteMediaClient.Callback? = null

    /** Custom data that identifies [episodeId] of [sourceId] in the media sent to the device. */
    fun episodeData(episodeId: Long?, sourceId: Long?): JSONObject? = episodeId?.let {
        JSONObject().put(EPISODE_ID, it).apply { sourceId?.let { put(SOURCE_ID, it) } }
    }

    fun episodeId(client: RemoteMediaClient): Long? = episodeId(client.mediaInfo?.customData)

    /** [episodeId] from the custom data of media sent through Google Cast. */
    fun episodeId(customData: JSONObject?): Long? = customData?.optLong(EPISODE_ID, -1L)?.takeIf { it > 0 }

    /** [episodeId] from the custom data a direct cast receiver reports. */
    fun episodeId(customData: JsonObject?): Long? = customData.long(EPISODE_ID)?.takeIf { it > 0 }

    private fun JsonObject?.long(key: String): Long? = (this?.get(key) as? JsonPrimitive)?.longOrNull

    /**
     * Where the connected device is in [episodeId] right now, or null when it plays something else
     * or nothing. Sending an episode again starts from here: the saved progress trails it by up to
     * [INTERVAL_MS]. Google Cast's session manager only answers on the main thread.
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

    /** Starts following cast sessions; later calls do nothing. */
    @Synchronized
    fun start(context: Context) {
        if (started) return
        started = true
        val appContext = context.applicationContext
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
        controller.state
            .onEach { state -> if (state?.phase == DirectCastState.Phase.CONNECTED) lastConnectedDirectState = state }
            .launchIn(scope)
        scope.launch {
            controller.state
                .map { it?.phase == DirectCastState.Phase.CONNECTED }
                .distinctUntilChanged()
                .collectLatest { connected ->
                    if (!connected) return@collectLatest
                    try {
                        while (true) {
                            delay(INTERVAL_MS)
                            val state = controller.state.value ?: continue
                            followDirectState(context, state)
                        }
                    } finally {
                        // Disconnecting ends the session between two ticks; keep where it was.
                        lastConnectedDirectState?.let { state ->
                            lastConnectedDirectState = null
                            withContext(NonCancellable) { followDirectState(context, state) }
                        }
                    }
                }
        }
    }

    @Volatile
    private var lastConnectedDirectState: DirectCastState? = null

    private suspend fun followDirectState(context: Context, state: DirectCastState) {
        val media = state.media ?: return
        if (media.idleReason == "FINISHED") {
            directPosition?.let { saveFinished(context, it) }
            directPosition = null
            return
        }
        if (!state.isPlayingOrPaused) return
        val position = state.episodePosition(System.currentTimeMillis()) ?: return
        if (!position.worthSavingAfter(directPosition, state.isPlaying)) return
        directPosition?.takeIf { it.episodeId != position.episodeId && it.nearEnd }
            ?.let { saveFinished(context, it) }
        directPosition = position
        savePosition(context, position)
    }

    private val DirectCastState.isPlayingOrPaused: Boolean
        get() = media?.playerState == CastV2Protocol.PlayerState.PLAYING ||
            media?.playerState == CastV2Protocol.PlayerState.PAUSED

    private fun DirectCastState.episodePosition(nowMs: Long): CastPosition? {
        val media = media ?: return null
        val episodeId = episodeId(media.customData) ?: return null
        val durationMs = media.durationSeconds?.takeIf { it > 0 }?.let { (it * 1000).toLong() } ?: return null
        val progressMs = (estimatedPositionSeconds(nowMs) * 1000).toLong()
        return CastPosition(episodeId, media.customData.long(SOURCE_ID), progressMs, durationMs)
    }

    private val RemoteMediaClient.isPlayingOrPaused: Boolean
        get() = playerState == MediaStatus.PLAYER_STATE_PLAYING || playerState == MediaStatus.PLAYER_STATE_PAUSED

    private fun RemoteMediaClient.episodePosition(progressMs: Long = approximateStreamPosition): CastPosition? {
        val episodeId = episodeId(this) ?: return null
        val durationMs = streamDuration.takeIf { it > 0 } ?: return null
        val sourceId = mediaInfo?.customData?.optLong(SOURCE_ID, -1L)?.takeIf { it != -1L }
        return CastPosition(episodeId, sourceId, progressMs, durationMs)
    }

    /** Saves where a paused or stopping Google Cast device is, which the progress ticks skip. */
    private fun saveGoogleCastStop(context: Context, client: RemoteMediaClient) {
        if (!client.isPlayingOrPaused) return
        val position = client.episodePosition() ?: return
        if (!position.worthSavingAfter(googleCastPosition, playing = false)) return
        googleCastPosition = position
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
                // A queue moves on to its next item without reporting that the last one finished.
                googleCastPosition?.takeIf { it.episodeId != position.episodeId && it.nearEnd }
                    ?.let { scope.launch { saveFinished(context, it) } }
                googleCastPosition = position
                scope.launch { savePosition(context, position) }
            }
        }
        val callback = object : RemoteMediaClient.Callback() {
            override fun onStatusUpdated() {
                val status = client.mediaStatus ?: return
                if (status.playerState == MediaStatus.PLAYER_STATE_PAUSED) saveGoogleCastStop(context, client)
                if (status.playerState != MediaStatus.PLAYER_STATE_IDLE) return
                if (status.idleReason != MediaStatus.IDLE_REASON_FINISHED) return
                val position = googleCastPosition ?: return
                googleCastPosition = null
                scope.launch { saveFinished(context, position) }
            }
        }
        client.addProgressListener(listener, INTERVAL_MS)
        client.registerCallback(callback)
        followSpeed(context, client)
        serverRetry?.let { trackedClient?.unregisterCallback(it) }
        serverRetry = GoogleCastServerRetry(context, client, scope).also(client::registerCallback)
        trackedClient = client
        progressListener = listener
        statusCallback = callback
    }

    private fun followSpeed(context: Context, client: RemoteMediaClient) {
        speedCallback?.let { trackedClient?.unregisterCallback(it) }
        val speed = CastPlaybackSpeed(context.appGraph.playerPreferences)
        val callback = object : RemoteMediaClient.Callback() {
            override fun onStatusUpdated() = speed.onStatusUpdated(client)
        }
        client.registerCallback(callback)
        speedCallback = callback
    }

    // The session's client is gone with it; the LAN servers stay up if another session took over.
    @Synchronized
    private fun onGoogleSessionEnded(context: Context, session: CastSession) {
        val activeOtherGoogleSession = runCatching {
            CastContext.getSharedInstance(context).sessionManager.currentCastSession
        }.getOrNull()?.let { it !== session && (it.isConnected || it.isConnecting) } == true
        if (trackedSession === session || (trackedSession == null && !activeOtherGoogleSession)) {
            progressListener?.let { trackedClient?.removeProgressListener(it) }
            statusCallback?.let { trackedClient?.unregisterCallback(it) }
            speedCallback?.let { trackedClient?.unregisterCallback(it) }
            serverRetry?.let { trackedClient?.unregisterCallback(it) }
            serverRetry = null
            trackedSession = null
            trackedClient = null
            progressListener = null
            statusCallback = null
            speedCallback = null
            googleCastPosition = null
        }
        val directSessionActive = context.appGraph.directCastController.session.value != null
        if (shouldStopCastProxy(activeOtherGoogleSession, staleCastSessions.isEnding(session), directSessionActive)) {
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
                finished = finished,
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            // One failed write must not stop following the session.
            logcat(LogPriority.ERROR, e) { "Cast: could not save the progress of episode ${position.episodeId}" }
        }
    }

    private class SessionListener(private val context: Context) : SessionManagerListener<CastSession> {
        override fun onSessionStarted(session: CastSession, sessionId: String) = track(context, session)
        override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) = track(context, session)
        override fun onSessionStarting(session: CastSession) = Unit
        override fun onSessionStartFailed(session: CastSession, error: Int) = Unit
        override fun onSessionEnding(session: CastSession) {
            session.remoteMediaClient?.let { saveGoogleCastStop(context, it) }
        }
        override fun onSessionEnded(session: CastSession, error: Int) = onGoogleSessionEnded(context, session)
        override fun onSessionResuming(session: CastSession, sessionId: String) = Unit
        override fun onSessionResumeFailed(session: CastSession, error: Int) = Unit
        override fun onSessionSuspended(session: CastSession, reason: Int) {
            session.remoteMediaClient?.let { saveGoogleCastStop(context, it) }
        }
    }
}
