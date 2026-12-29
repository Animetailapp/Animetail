package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import com.google.android.gms.cast.framework.CastContext
import mihon.app.di.appGraph

/**
 * Ends the cast session of either [CastBackend], connected or still connecting.
 * Must be called from the main thread.
 */
fun disconnectCast(context: Context) {
    context.appGraph.directCastController.endSession()
    // Cast needs Google Play services, which some devices lack.
    runCatching { CastContext.getSharedInstance(context.applicationContext).sessionManager }
        .getOrNull()
        ?.takeIf { it.currentCastSession != null }
        ?.endCurrentSession(true)
}
