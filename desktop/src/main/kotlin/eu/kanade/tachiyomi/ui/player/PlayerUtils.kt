package eu.kanade.tachiyomi.ui.player

import java.util.Locale

/**
 * Pure JVM player formatting and time utilities matching Android's `PlayerUtils`.
 */
object PlayerUtils {
    fun prettyTime(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val secs = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, secs)
        }
    }

    fun prettyTimeMs(millis: Long): String = prettyTime((millis / 1000L).toInt())

    fun clampSpeed(speed: Double): Double = speed.coerceIn(0.25, 4.0)

    fun clampVolume(volume: Int): Int = volume.coerceIn(0, 150)

    fun formatPercent(current: Double, total: Double): String {
        if (total <= 0.0) return "0%"
        return "${((current / total).coerceIn(0.0, 1.0) * 100.0).toInt()}%"
    }
}
