package eu.kanade.tachiyomi.ui.download.library.data

import java.io.File

/**
 * Pure JVM external playlist entry and M3U writer matching Android's `ExternalDownloadPlaylist`.
 */
data class ExternalPlaylistEntry(
    val title: String,
    val pathOrUrl: String,
    val durationSeconds: Long = -1L,
)

fun Appendable.writeDownloadPlaylist(title: String, entries: List<ExternalPlaylistEntry>) {
    appendLine("#EXTM3U")
    appendLine("#PLAYLIST:${title.replace('\n', ' ').trim()}")
    entries.forEach { entry ->
        val safeTitle = entry.title.replace('\n', ' ').trim()
        appendLine("#EXTINF:${entry.durationSeconds},$safeTitle")
        appendLine(entry.pathOrUrl)
    }
}

fun writeDownloadPlaylistFile(targetFile: File, title: String, entries: List<ExternalPlaylistEntry>): File {
    targetFile.parentFile?.mkdirs()
    targetFile.bufferedWriter(Charsets.UTF_8).use { writer ->
        writer.writeDownloadPlaylist(title, entries)
    }
    return targetFile
}
