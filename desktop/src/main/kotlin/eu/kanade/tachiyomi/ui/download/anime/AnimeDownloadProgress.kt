package eu.kanade.tachiyomi.ui.download.anime

import java.util.Locale

data class TransferEstimate(
    val bytesPerSecond: Double,
    val etaSeconds: Long?,
)

/**
 * Pure JVM download transfer speed & ETA estimator matching Android's `AnimeDownloadProgress`.
 */
object TransferEstimator {
    fun estimate(
        bytesDownloaded: Long,
        totalBytes: Long,
        elapsedMs: Long,
    ): TransferEstimate {
        if (bytesDownloaded <= 0L || elapsedMs <= 0L) {
            return TransferEstimate(bytesPerSecond = 0.0, etaSeconds = null)
        }
        val bps = bytesDownloaded * 1000.0 / elapsedMs.toDouble()
        val remaining = (totalBytes - bytesDownloaded).coerceAtLeast(0L)
        val eta = if (totalBytes > 0L && bps > 0.0) (remaining / bps).toLong() else null
        return TransferEstimate(bytesPerSecond = bps, etaSeconds = eta)
    }
}

object DownloadFormat {
    fun speedText(bytesPerSecond: Double): String {
        if (bytesPerSecond <= 0.0) return "0 B/s"
        val kb = bytesPerSecond / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB/s", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.2f MB/s", mb)
    }

    fun etaText(etaSeconds: Long?): String {
        if (etaSeconds == null || etaSeconds < 0L) return "—"
        val hours = etaSeconds / 3600L
        val minutes = (etaSeconds % 3600L) / 60L
        val seconds = etaSeconds % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }
}
