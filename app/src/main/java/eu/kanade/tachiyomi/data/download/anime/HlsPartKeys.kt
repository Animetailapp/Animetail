package eu.kanade.tachiyomi.data.download.anime

import okhttp3.HttpUrl
import java.util.concurrent.ConcurrentHashMap

/**
 * Names the HLS segments of a video so that they are recognized in a later attempt, when its links
 * may have been signed again: same paths, other query.
 *
 * The query is only left out when the paths alone tell the entries of a playlist apart. It is kept
 * for encrypted segments too, whose key can change along with the links.
 */
internal class HlsPartKeys {

    private val inputs = ConcurrentHashMap<HttpUrl, String>()
    private val entryKeys = ConcurrentHashMap<HttpUrl, String>()
    private val inputByPath = ConcurrentHashMap<String, HttpUrl>()

    /** Registers an input given to FFmpeg: the video, or a separate audio or subtitle track. */
    fun addInput(url: HttpUrl) {
        val sharesPath = inputByPath.putIfAbsent(url.encodedPath, url).let { it != null && it != url }
        inputs.putIfAbsent(url, if (sharesPath) url.toString() else url.encodedPath)
    }

    /** Registers the [entries] (segments or other playlists) of [playlist], whose content is [text]. */
    fun addPlaylist(playlist: HttpUrl, text: String, entries: List<HttpUrl>) {
        val playlistKey = entryKeys[playlist] ?: inputs[playlist] ?: playlist.toString()
        val urls = entries.toSet()
        val pathsAreUnique = urls.distinctBy { it.encodedPath }.size == urls.size
        val isEncrypted = ENCRYPTED.containsMatchIn(text)
        urls.forEach { url ->
            val name = if (pathsAreUnique && !isEncrypted) url.encodedPath else url.toString()
            entryKeys.putIfAbsent(url, "$playlistKey|$name")
        }
    }

    /** Null for a URL that isn't in any playlist, such as a video file. */
    operator fun get(url: HttpUrl): String? = entryKeys[url]

    private companion object {
        val ENCRYPTED = Regex("""#EXT-X-(SESSION-)?KEY:(?!.*METHOD=NONE)""")
    }
}
