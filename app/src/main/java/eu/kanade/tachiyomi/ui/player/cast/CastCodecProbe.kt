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

/** What a look at a video's first bytes says about casting it. */
enum class CastVideoProbe { PLAYABLE, AV1, BROKEN }

/** Checks before casting whether a video is AV1 (see [Av1Detection]) or its link already fails. */
class CastCodecProbe(client: OkHttpClient) {

    private val client = client.newBuilder().callTimeout(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS).build()

    /** Whether [video] is an HLS stream with AV1 video. Anything that can't be read counts as not AV1. */
    suspend fun isAv1(video: Video): Boolean = probe(video) == CastVideoProbe.AV1

    /**
     * Reads the start of [video]. A link the host refuses, like MEGA's once its transfer quota is
     * used up, is [CastVideoProbe.BROKEN]; one that can't be read for other reasons, e.g. a
     * timeout, still counts as playable.
     */
    suspend fun probe(video: Video): CastVideoProbe = probe(video.videoUrl, video.headers ?: Headers.headersOf())

    /** Like the other [isAv1], for a [url] already sent to a device, which needs no headers. */
    suspend fun isAv1(url: String): Boolean = probe(url, Headers.headersOf()) == CastVideoProbe.AV1

    private suspend fun probe(url: String, headers: Headers): CastVideoProbe = withContext(Dispatchers.IO) {
        val videoUrl = url.toHttpUrlOrNull() ?: return@withContext CastVideoProbe.PLAYABLE
        try {
            probeStream(videoUrl, headers)
        } catch (e: HttpStatusException) {
            logcat(LogPriority.DEBUG, e) { "The host refused a video before casting it" }
            CastVideoProbe.BROKEN
        } catch (e: IOException) {
            logcat(LogPriority.DEBUG, e) { "Couldn't check the codec of a video before casting it" }
            CastVideoProbe.PLAYABLE
        }
    }

    /** Whether [url] still serves its video. Unlike [probe], one that can't be reached counts as broken. */
    suspend fun serves(url: String): Boolean = withContext(Dispatchers.IO) {
        val videoUrl = url.toHttpUrlOrNull() ?: return@withContext false
        try {
            probeStream(videoUrl, Headers.headersOf())
            true
        } catch (e: IOException) {
            logcat(LogPriority.DEBUG, e) { "A video sent before no longer answers" }
            false
        }
    }

    private fun probeStream(url: HttpUrl, headers: Headers): CastVideoProbe {
        val playlist = fetchPlaylist(url, headers) ?: return CastVideoProbe.PLAYABLE
        if (Av1Detection.declaredInPlaylist(playlist)) return CastVideoProbe.AV1
        val variantUrl = HlsPlaylist.highestVariant(playlist, url)
        val mediaUrl = variantUrl ?: url
        val mediaPlaylist = variantUrl?.let { fetchPlaylist(it, headers) } ?: playlist
        // Hosts that sign each segment can serve the playlist and still refuse what it lists.
        HlsPlaylist.mediaSegments(mediaPlaylist, mediaUrl).firstOrNull()?.let { fetchStart(it, headers) }
        val initUrl = Av1Detection.initSegmentUrl(mediaPlaylist, mediaUrl) ?: return CastVideoProbe.PLAYABLE
        val av1 = Av1Detection.isAv1InitSegment(fetchStart(initUrl, headers))
        return if (av1) CastVideoProbe.AV1 else CastVideoProbe.PLAYABLE
    }

    // Progressive videos answer with their first bytes, which never start like a playlist.
    private fun fetchPlaylist(url: HttpUrl, headers: Headers): String? =
        String(fetchStart(url, headers), Charsets.UTF_8).takeIf(HlsPlaylist::startsLikePlaylist)

    private fun fetchStart(url: HttpUrl, headers: Headers): ByteArray {
        val request = Request.Builder().url(url).headers(headers).build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw HttpStatusException(response.code)
            response.peekBody(MAX_BYTES).bytes()
        }
    }

    private class HttpStatusException(code: Int) : IOException("HTTP $code")

    private companion object {
        const val PROBE_TIMEOUT_SECONDS = 8L
        const val MAX_BYTES = 256L * 1024
    }
}
