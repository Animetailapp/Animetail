package eu.kanade.tachiyomi.torrentutils.model

import java.net.URLEncoder

data class TorrentFile(
    val path: String,
    val indexFile: Int,
    val size: Long,
    private val torrentHash: String,
    private val trackers: List<String> = emptyList(),
) {
    fun toMagnetURI(): String {
        val trackersEncoded = trackers.joinToString("&tr=") { URLEncoder.encode(it, "UTF-8") }
        val tr = if (trackersEncoded.isNotEmpty()) "&tr=$trackersEncoded" else ""
        return "magnet:?xt=urn:btih:$torrentHash$tr&index=$indexFile"
    }
}
