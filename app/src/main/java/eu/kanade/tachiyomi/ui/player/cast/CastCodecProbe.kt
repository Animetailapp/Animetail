package eu.kanade.tachiyomi.ui.player.cast

import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.ui.player.cache.HlsPlaylist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import logcat.LogPriority
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import tachiyomi.core.common.util.system.logcat
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Checks before casting whether a video is AV1, see [Av1Detection]. */
class CastCodecProbe(client: OkHttpClient) {

    private val client = client.newBuilder().callTimeout(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS).build()

    /** Whether [video] is an HLS stream with AV1 video. Anything that can't be read counts as not AV1. */
    suspend fun isAv1(video: Video): Boolean = withContext(Dispatchers.IO) {
        val url = video.videoUrl.toHttpUrlOrNull() ?: return@withContext false
        val headers = video.headers ?: Headers.headersOf()
        try {
            val playlist = fetchPlaylist(url, headers) ?: return@withContext false
            if (Av1Detection.declaredInPlaylist(playlist)) return@withContext true
            val variantUrl = HlsPlaylist.highestVariant(playlist, url)
            val mediaPlaylist = variantUrl?.let { fetchPlaylist(it, headers) } ?: playlist
            val initUrl = Av1Detection.initSegmentUrl(mediaPlaylist, variantUrl ?: url) ?: return@withContext false
            Av1Detection.isAv1InitSegment(fetchStart(initUrl, headers))
        } catch (e: IOException) {
            logcat(LogPriority.DEBUG, e) { "Couldn't check the codec of a video before casting it" }
            false
        }
    }

    // Progressive videos answer with their first bytes, which never start like a playlist.
    private fun fetchPlaylist(url: HttpUrl, headers: Headers): String? =
        String(fetchStart(url, headers), Charsets.UTF_8).takeIf(HlsPlaylist::startsLikePlaylist)

    private fun fetchStart(url: HttpUrl, headers: Headers): ByteArray {
        val request = Request.Builder().url(url).headers(headers).build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            response.peekBody(MAX_BYTES).bytes()
        }
    }

    private companion object {
        const val PROBE_TIMEOUT_SECONDS = 8L
        const val MAX_BYTES = 256L * 1024
    }
}
