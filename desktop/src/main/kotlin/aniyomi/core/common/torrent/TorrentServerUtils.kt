package aniyomi.core.common.torrent

import aniyomi.core.common.torrent.model.FileStats
import aniyomi.core.common.torrent.model.Torrent
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.net.URLEncoder

/**
 * Pure-JVM desktop adaptation of Android `TorrentServerUtils` targeting the configured
 * local/remote TorrServer HTTP endpoint via [TorrentServerApi].
 */
@Inject
@SingleIn(AppScope::class)
class TorrentServerUtils(
    private val preferences: TorrentPreferences,
    private val api: TorrentServerApi,
) {
    private val animeTrackers: String
        get() = preferences.torrServerTrackers().get()
            .split("\n")
            .filter { it.isNotBlank() }
            .joinToString(",\n")

    fun getTrackersList(): String = animeTrackers

    suspend fun getTorrentPlayLink(torrent: Torrent, index: TorrentFileIndex, videoTitle: String): String {
        val files = torrent.fileStats?.takeIf { it.isNotEmpty() } ?: awaitFiles(torrent.hash)
        val fileId = TorrentFileSelector.select(files, index, videoTitle) ?: index.fallbackId
        return getTorrentPlayLink(torrent.copy(fileStats = files), fileId)
    }

    private suspend fun awaitFiles(hash: String?): List<FileStats> {
        if (hash == null) return emptyList()
        return withTimeoutOrNull(FILE_LIST_TIMEOUT_MS) {
            var files: List<FileStats>? = null
            while (files.isNullOrEmpty()) {
                files = runCatching { api.getTorrent(hash).fileStats }.getOrNull()
                if (files.isNullOrEmpty()) delay(FILE_LIST_POLL_MS)
            }
            files
        }.orEmpty()
    }

    fun getTorrentPlayLink(torr: Torrent, index: Int): String {
        val file = torr.fileStats?.firstOrNull { it.id == index }
        val name = file?.let { File(it.path).name } ?: torr.title
        return "http://127.0.0.1:${api.getPort()}/stream/${name.urlEncode()}?link=${torr.hash}&index=$index&play"
    }

    private fun String.urlEncode(): String = URLEncoder.encode(this, Charsets.UTF_8.name())

    private companion object {
        const val FILE_LIST_TIMEOUT_MS = 30_000L
        const val FILE_LIST_POLL_MS = 500L
    }
}
