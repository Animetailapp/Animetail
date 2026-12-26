package eu.kanade.presentation.download.library.components

object DownloadedItemTexts {
    fun subtitle(sourceName: String, sizeBytes: Long, count: Int): String = buildString {
        if (sourceName.isNotBlank()) append(sourceName)
        if (count > 0) {
            if (isNotEmpty()) append(" · ")
            append(count)
        }
        if (sizeBytes > 0L) {
            if (isNotEmpty()) append(" · ")
            append(DownloadTexts.formatFileSize(sizeBytes))
        }
    }
}
