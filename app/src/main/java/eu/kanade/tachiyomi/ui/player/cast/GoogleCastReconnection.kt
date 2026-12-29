package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import androidx.annotation.VisibleForTesting
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import com.google.android.gms.cast.CastDevice
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import logcat.LogPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.tail.TLMR
import kotlin.time.Duration.Companion.seconds

/** Connects to the Google Cast device that was lost and continues the queue kept in [GoogleCastStoppedQueue]. */
object GoogleCastReconnection {

    private val scope = MainScope()
    private var connectJob: Job? = null
    private var resumeJob: Job? = null

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    /** Looks for the lost device and connects to it, telling the user when it can't be reached. */
    fun start(context: Context) {
        val device = GoogleCastStoppedQueue.lostDevice.value ?: return
        if (connectJob?.isActive == true || resumeJob?.isActive == true) return
        val appContext = context.applicationContext
        connectJob = scope.launch {
            _isRunning.value = true
            try {
                val session = connect(appContext, device)
                if (session == null) {
                    appContext.toast(TLMR.strings.cast_connection_error)
                } else {
                    resume(appContext, session)
                    resumeJob?.join()
                }
            } finally {
                _isRunning.value = false
            }
        }
    }

    /**
     * Continues the kept queue on [session]: a receiver that never stopped playing it is left alone, any
     * other one gets it loaded where it was.
     */
    fun resume(context: Context, session: CastSession) {
        if (resumeJob?.isActive == true) return
        val client = session.remoteMediaClient ?: return
        val appContext = context.applicationContext
        resumeJob = scope.launch {
            val lost = GoogleCastStoppedQueue.stopped.value ?: return@launch
            if (client.confirmsPlaying(lost)) {
                GoogleCastStoppedQueue.clear()
                return@launch
            }
            val speed = CastPlaybackSpeed(appContext.appGraph.playerPreferences).current.toDouble()
            val request = GoogleCastStoppedQueue.resumeRequest(withWorkingLink(appContext, lost), speed)
            if (client.load(request).awaitResult().status.isSuccess) {
                GoogleCastStoppedQueue.clear()
            } else {
                GoogleCastStoppedQueue.deviceFound()
                appContext.toast(TLMR.strings.cast_error_loading)
            }
        }
    }

    /** Stops trying, e.g. because the user gave the lost video up. */
    fun cancel() {
        connectJob?.cancel()
        resumeJob?.cancel()
    }

    private suspend fun connect(context: Context, device: GoogleCastStoppedQueue.Device): CastSession? {
        val castContext = runCatching { CastContext.getSharedInstance(context) }.getOrNull() ?: return null
        val sessions = castContext.sessionManager
        sessions.currentCastSession?.takeIf { it.isConnected }?.let { return it }
        val selector = castContext.mergedSelector ?: return null
        sessions.endStaleSession()
        val router = MediaRouter.getInstance(context)
        val route = findRoute(router, selector, device) ?: return null
        router.selectRoute(route)
        return withTimeoutOrNull(CONNECT_TIMEOUT) {
            while (sessions.currentCastSession?.isConnected != true) delay(POLL_MS)
            sessions.currentCastSession
        }
    }

    // Routes only stay up to date while something scans for them.
    private suspend fun findRoute(
        router: MediaRouter,
        selector: MediaRouteSelector,
        device: GoogleCastStoppedQueue.Device,
    ): MediaRouter.RouteInfo? {
        val scan = object : MediaRouter.Callback() {}
        router.addCallback(selector, scan, MediaRouter.CALLBACK_FLAG_PERFORM_ACTIVE_SCAN)
        try {
            return withTimeoutOrNull(DISCOVERY_TIMEOUT) {
                var route = router.routeOf(device)
                while (route == null) {
                    delay(POLL_MS)
                    route = router.routeOf(device)
                }
                route
            }
        } finally {
            router.removeCallback(scan)
        }
    }

    private fun MediaRouter.routeOf(device: GoogleCastStoppedQueue.Device) =
        routes.firstOrNull { it.isEnabled && CastDevice.getFromBundle(it.extras)?.deviceId == device.id }

    /** Whether the receiver itself answers that it plays [lost]: the client may still hold the status it had before. */
    @VisibleForTesting
    internal suspend fun RemoteMediaClient.confirmsPlaying(lost: GoogleCastStoppedQueue.Stopped): Boolean {
        val answer = withTimeoutOrNull(STATUS_TIMEOUT) { requestStatus().awaitResult() }
        return answer?.status?.isSuccess == true && stillPlays(lost)
    }

    private fun RemoteMediaClient.stillPlays(lost: GoogleCastStoppedQueue.Stopped): Boolean =
        hasMediaSession() &&
            playerState != MediaStatus.PLAYER_STATE_IDLE &&
            playerState != MediaStatus.PLAYER_STATE_UNKNOWN &&
            mediaInfo?.contentId == lost.media.contentId

    private suspend fun withWorkingLink(
        context: Context,
        lost: GoogleCastStoppedQueue.Stopped,
    ): GoogleCastStoppedQueue.Stopped {
        val episodeId = CastProgressSync.episodeId(lost.media.customData) ?: return lost
        return try {
            val sender = EpisodeCastSender(context)
            if (sender.linkWorks(lost.media.contentId)) return lost
            sender.freshRequest(episodeId)?.mediaInfo?.let(lost::withCurrentMedia) ?: lost
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.WARN, e) { "Google Cast: couldn't get a new link for the lost video" }
            lost
        }
    }

    private const val POLL_MS = 250L
    private val STATUS_TIMEOUT = 5.seconds
    private val DISCOVERY_TIMEOUT = 10.seconds
    private val CONNECT_TIMEOUT = 30.seconds
}
