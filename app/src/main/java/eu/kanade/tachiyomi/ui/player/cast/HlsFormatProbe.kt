package eu.kanade.tachiyomi.ui.player.cast

import eu.kanade.tachiyomi.animesource.model.Track
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.ui.player.cache.HlsPlaylist
import logcat.LogPriority
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import tachiyomi.core.common.util.system.logcat
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Reads the playlists of an HLS stream to learn its [HlsSegmentFormats]. The URL is the one the
 * cast device gets, so the cast proxy adds the source's headers and keeps the playlists for the
 * device's own requests.
 */
class HlsFormatProbe(client: OkHttpClient) {

    // Casting waits for this, so a slow host falls back to the usual format instead.
    private val client = client.newBuilder().callTimeout(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS).build()

    /** Formats of the stream at [playlistUrl], or [HlsSegmentFormats.MPEG_TS] when it can't be read. */
    fun formatsOf(playlistUrl: String): HlsSegmentFormats {
        val url = playlistUrl.toHttpUrlOrNull() ?: return HlsSegmentFormats.MPEG_TS
        return try {
            val playlist = fetch(url)
            val variantUrl = HlsPlaylist.highestVariant(playlist, url)
                ?: return HlsSegmentFormats.detect(playlist, audioPlaylist = null)
            val audioPlaylist = HlsSegmentFormats.audioPlaylistUrl(playlist, url)?.let(::fetch)
            HlsSegmentFormats.detect(fetch(variantUrl), audioPlaylist)
        } catch (e: IOException) {
            logcat(LogPriority.WARN, e) { "Couldn't read the HLS playlists, casting them as MPEG-TS" }
            HlsSegmentFormats.MPEG_TS
        }
    }

    /**
     * Audio playlists [video] has besides its own one, which the device gets as [playlistUrl]. A device that
     * gets only the video plays it silent. Empty when the video isn't HLS or its playlist lists the audio already.
     */
    fun separateAudioOf(video: Video, playlistUrl: String): List<Track> {
        if (HLS_EXTENSION !in video.videoUrl) return emptyList()
        val audioTracks = video.audioTracks.filter { HLS_EXTENSION in it.url }
        return if (audioTracks.isNotEmpty() && isMediaPlaylist(playlistUrl)) audioTracks else emptyList()
    }

    /** Whether [playlistUrl] lists the segments of one stream, instead of the versions and audio of a video. */
    fun isMediaPlaylist(playlistUrl: String): Boolean {
        val url = playlistUrl.toHttpUrlOrNull() ?: return false
        return try {
            HlsPlaylist.mediaSegments(fetch(url), url).isNotEmpty()
        } catch (e: IOException) {
            logcat(LogPriority.WARN, e) { "Couldn't read the HLS playlist to add its audio" }
            false
        }
    }

    private fun fetch(url: HttpUrl): String =
        client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code} for the playlist")
            response.body.string()
        }

    private companion object {
        const val PROBE_TIMEOUT_SECONDS = 8L
        const val HLS_EXTENSION = ".m3u8"
    }
}
