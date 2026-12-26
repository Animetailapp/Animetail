package eu.kanade.tachiyomi.ui.player.cast

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * 1:1 desktop port of Android's `HlsFormatProbe`.
 */
class HlsFormatProbe(client: OkHttpClient = OkHttpClient()) {
    private val client = client.newBuilder()
        .callTimeout(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    fun formatsOf(playlistUrl: String): HlsSegmentFormats {
        val url = playlistUrl.toHttpUrlOrNull() ?: return HlsSegmentFormats.MPEG_TS
        return try {
            val playlist = fetch(url)
            val variantUrl = highestVariant(playlist, url)
                ?: return HlsSegmentFormats.detect(playlist, audioPlaylist = null)
            val audioPlaylist = HlsSegmentFormats.audioPlaylistUrl(playlist, url)?.let(::fetch)
            HlsSegmentFormats.detect(fetch(variantUrl), audioPlaylist)
        } catch (_: IOException) {
            HlsSegmentFormats.MPEG_TS
        }
    }

    private fun highestVariant(masterPlaylist: String, baseUrl: HttpUrl): HttpUrl? {
        val lines = masterPlaylist.lines().map { it.trim() }
        var bestBandwidth = -1L
        var bestUrl: HttpUrl? = null
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.startsWith("#EXT-X-STREAM-INF")) {
                val bw = BANDWIDTH_REGEX.find(line)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                val nextLine = lines.getOrNull(i + 1)?.takeIf { it.isNotEmpty() && !it.startsWith("#") }
                val resolved = nextLine?.let(baseUrl::resolve)
                if (resolved != null && bw >= bestBandwidth) {
                    bestBandwidth = bw
                    bestUrl = resolved
                }
                i += 2
            } else {
                i++
            }
        }
        return bestUrl
    }

    private fun fetch(url: HttpUrl): String =
        client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code} for playlist")
            response.body.string()
        }

    private companion object {
        const val PROBE_TIMEOUT_SECONDS = 8L
        val BANDWIDTH_REGEX = Regex("""BANDWIDTH=(\d+)""")
    }
}
