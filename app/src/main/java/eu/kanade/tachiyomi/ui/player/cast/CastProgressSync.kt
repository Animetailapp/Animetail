package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import logcat.LogPriority
import mihon.app.di.appGraph
import org.json.JSONObject
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.items.episode.model.EpisodeUpdate

/**
 * Saves the progress of the episode playing on a cast device into the library, whichever screen
 * sent it and even after the player is closed, and marks it seen past the player's progress
 * setting. Episodes are recognized by the id put in the media with [episodeData]. It follows Google
 * Cast sessions and the direct backend's session alike.
 */
object CastProgressSync {

    private const val EPISODE_ID = "episodeId"
    private const val SOURCE_ID = "sourceId"
    private const val INTERVAL_MS = 10_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false
    private var trackedClient: RemoteMediaClient? = null
    private var progressListener: RemoteMediaClient.ProgressListener? = null

    /** Custom data that identifies [episodeId] of [sourceId] in the media sent to the device. */
    fun episodeData(episodeId: Long?, sourceId: Long?): JSONObject? = episodeId?.let {
        JSONObject().put(EPISODE_ID, it).apply { sourceId?.let { put(SOURCE_ID, it) } }
    }

    fun episodeId(client: RemoteMediaClient): Long? =
        client.mediaInfo?.customData?.optLong(EPISODE_ID, -1L)?.takeIf { it > 0 }

    /** [episodeId] from the custom data a direct cast receiver reports. */
    fun episodeId(customData: JsonObject?): Long? = customData.long(EPISODE_ID)?.takeIf { it > 0 }

    private fun JsonObject?.long(key: String): Long? = (this?.get(key) as? JsonPrimitive)?.longOrNull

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
        scope.launch {
            controller.state
                .map { it?.phase == DirectCastState.Phase.CONNECTED }
                .distinctUntilChanged()
                .collectLatest { connected ->
                    if (!connected) return@collectLatest
                    while (true) {
                        delay(INTERVAL_MS)
                        val state = controller.state.value ?: continue
                        val media = state.media?.takeIf { state.isPlaying } ?: continue
                        val episodeId = episodeId(media.customData) ?: continue
                        val durationMs = media.durationSeconds?.takeIf { it > 0 }?.let { (it * 1000).toLong() }
                            ?: continue
                        val progressMs = (state.estimatedPositionSeconds(System.currentTimeMillis()) * 1000).toLong()
                        try {
                            save(context, episodeId, media.customData.long(SOURCE_ID), progressMs, durationMs)
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            // One failed write must not stop following the session.
                            logcat(LogPriority.ERROR, e) { "Cast: could not save the progress of episode $episodeId" }
                        }
                    }
                }
        }
    }

    @Synchronized
    private fun track(context: Context, session: CastSession) {
        val client = session.remoteMediaClient ?: return
        if (client == trackedClient) return
        progressListener?.let { trackedClient?.removeProgressListener(it) }
        val listener = RemoteMediaClient.ProgressListener { progressMs, durationMs ->
            if (client.isPlaying && durationMs > 0) {
                val episodeId = episodeId(client) ?: return@ProgressListener
                val sourceId = client.mediaInfo?.customData?.optLong(SOURCE_ID, -1L)?.takeIf { it != -1L }
                scope.launch { save(context, episodeId, sourceId, progressMs, durationMs) }
            }
        }
        client.addProgressListener(listener, INTERVAL_MS)
        trackedClient = client
        progressListener = listener
    }

    // The session's client is gone with it; the LAN servers started for casting are closed too.
    @Synchronized
    private fun untrack() {
        progressListener?.let { trackedClient?.removeProgressListener(it) }
        trackedClient = null
        progressListener = null
        CastVideoUrl.stop()
    }

    private suspend fun save(context: Context, episodeId: Long, sourceId: Long?, progressMs: Long, durationMs: Long) {
        val graph = context.appGraph
        if (graph.getAnimeIncognitoState.await(sourceId)) return
        val seen = progressMs >= durationMs * graph.playerPreferences.progressPreference().get()
        graph.updateEpisode.await(
            EpisodeUpdate(
                id = episodeId,
                seen = true.takeIf { seen },
                lastSecondSeen = progressMs,
                totalSeconds = durationMs,
            ),
        )
    }

    private class SessionListener(private val context: Context) : SessionManagerListener<CastSession> {
        override fun onSessionStarted(session: CastSession, sessionId: String) = track(context, session)
        override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) = track(context, session)
        override fun onSessionStarting(session: CastSession) = Unit
        override fun onSessionStartFailed(session: CastSession, error: Int) = Unit
        override fun onSessionEnding(session: CastSession) = Unit
        override fun onSessionEnded(session: CastSession, error: Int) = untrack()
        override fun onSessionResuming(session: CastSession, sessionId: String) = Unit
        override fun onSessionResumeFailed(session: CastSession, error: Int) = Unit
        override fun onSessionSuspended(session: CastSession, reason: Int) = Unit
    }
}
