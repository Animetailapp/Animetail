package aniyomi.core.common.torrent

import aniyomi.core.common.torrent.model.FileStats
import aniyomi.core.common.torrent.model.Torrent
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import xyz.secozzi.torrserver.TorrServer
import java.io.File
import java.net.URLEncoder
import kotlin.text.split

@Inject
@SingleIn(AppScope::class)
class TorrentServerUtils(
    preferences: TorrentPreferences,
    private val api: TorrentServerApi,
) {
    private val animeTrackers = preferences.torrServerTrackers().get()
        .split("\n")
        .joinToString(",\n")

    fun setTrackersList() {
        TorrServer.addTrackers(animeTrackers)
    }

    /**
     * Link to the file of [torrent] that [videoTitle] or [index] points to (see [TorrentFileSelector]).
     * Waits for the torrent's file list first, since a just-added magnet has none yet; without one
     * in time, [index] is requested as is.
     */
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
        val file = torr.fileStats?.firstOrNull {
            it.id == index
        }
        val name = file?.let { File(it.path).name } ?: torr.title
        return "http://127.0.0.1:${api.getPort()}/stream/${name.urlEncode()}?link=${torr.hash}&index=$index&play"
    }

    private fun String.urlEncode(): String = URLEncoder.encode(this, "utf8")

    private companion object {
        // TorrServer gives up on a torrent's metadata after about as long.
        const val FILE_LIST_TIMEOUT_MS = 30_000L
        const val FILE_LIST_POLL_MS = 500L
    }
}
