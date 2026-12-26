package eu.kanade.tachiyomi.util.system

import android.content.Context

/**
 * Desktop builds are never Android TV boxes.
 */
fun isTvBox(@Suppress("UNUSED_PARAMETER") context: Context? = null): Boolean = false
