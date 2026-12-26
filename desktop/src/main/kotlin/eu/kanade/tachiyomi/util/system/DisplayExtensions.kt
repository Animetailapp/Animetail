package eu.kanade.tachiyomi.util.system

import android.content.Context

/**
 * Pure-JVM desktop display helpers matching Android `DisplayExtensions`.
 */
fun Context?.isNightMode(): Boolean = false

fun Context?.isNavigationBarNeedsScrim(): Boolean = false
