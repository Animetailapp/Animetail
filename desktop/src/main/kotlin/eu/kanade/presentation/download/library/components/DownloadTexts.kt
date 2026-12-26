package eu.kanade.presentation.download.library.components

import java.util.Locale

object DownloadTexts {
    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
        return String.format(Locale.US, "%.2f GB", mb / 1024.0)
    }

    fun formatPercent(progress: Float): String =
        "${(progress.coerceIn(0f, 1f) * 100f).toInt()}%"
}
