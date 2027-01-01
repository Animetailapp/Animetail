package eu.kanade.tachiyomi.util.system

import android.content.Context

/**
 * Pure-JVM desktop replacement for Android `InternalResourceHelper`.
 */
object InternalResourceHelper {
    fun getBoolean(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") resName: String,
        defaultValue: Boolean,
    ): Boolean =
        defaultValue
}
