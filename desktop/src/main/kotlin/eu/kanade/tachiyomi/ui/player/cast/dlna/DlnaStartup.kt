package eu.kanade.tachiyomi.ui.player.cast.dlna

/**
 * Pure JVM DLNA startup coordinator matching Android's `DlnaStartup`.
 */
object DlnaStartup {
    fun initialSeekSeconds(savedPositionMs: Long, durationMs: Long, completionThreshold: Double = 0.85): Double {
        if (savedPositionMs <= 0L) return 0.0
        if (durationMs > 0L && savedPositionMs.toDouble() / durationMs.toDouble() >= completionThreshold) return 0.0
        return savedPositionMs / 1000.0
    }
}
