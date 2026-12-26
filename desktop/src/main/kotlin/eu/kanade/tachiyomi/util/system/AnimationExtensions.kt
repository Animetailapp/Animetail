package eu.kanade.tachiyomi.util.system

import android.content.Context

/**
 * Pure-JVM desktop animation duration scale helper (1.0x default).
 */
val Context?.animatorDurationScale: Float
    get() = 1f
