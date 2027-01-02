package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import com.google.android.gms.cast.framework.CastContext
import mihon.app.di.appGraph

/**
 * Ends the cast session of either [CastBackend], connected or still connecting, and forgets everything
 * sent to it. DLNA has its own setting and is left alone. Must be called from the main thread.
 */
fun disconnectCast(context: Context) {
    context.appGraph.directCastController.endSession()
    // Cast needs Google Play services, which some devices lack.
    runCatching { CastContext.getSharedInstance(context.applicationContext).sessionManager }
        .getOrNull()
        ?.takeIf { it.currentCastSession != null }
        ?.endCurrentSession(true)
    clearGoogleCastQueue()
}

/** Forgets the queue, the history and the stopped video kept on the phone for Google Cast. */
fun clearGoogleCastQueue() {
    GoogleCastQueueHistory.clear()
    GoogleCastStoppedQueue.clear()
    GoogleCastQueueTracker.clear()
}
