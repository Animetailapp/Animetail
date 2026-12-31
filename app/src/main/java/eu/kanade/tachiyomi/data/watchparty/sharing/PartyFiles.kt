package eu.kanade.tachiyomi.data.watchparty.sharing

import android.content.Context
import androidx.core.net.toUri
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat

internal object PartyFiles {
    /** Null when the file at [uri] can't be read. */
    fun sizeOf(context: Context, uri: String): Long? = try {
        context.contentResolver.openAssetFileDescriptor(uri.toUri(), "r")?.use { it.length }?.takeIf { it > 0 }
    } catch (e: Exception) {
        logcat(LogPriority.DEBUG, e) { "A file of the watch party can't be read" }
        null
    }
}
