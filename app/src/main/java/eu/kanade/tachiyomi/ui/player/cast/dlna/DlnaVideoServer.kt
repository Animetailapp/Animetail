package eu.kanade.tachiyomi.ui.player.cast.dlna

import android.content.Context
import android.net.Uri
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.player.service.SourceServerLeases
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import eu.kanade.tachiyomi.ui.player.cast.CastVideoUrl
import eu.kanade.tachiyomi.ui.player.cast.HlsFormatProbe
import fi.iki.elonen.NanoHTTPD.SOCKET_READ_TIMEOUT
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mihon.app.di.appGraph

/** A video of an episode and the second to start it from. */
internal class DlnaEpisodeVideo(val video: Video, val startSeconds: Double)

/**
 * A video exposed on the local network for a renderer to fetch. Every video has servers of its
 * own, so the one that plays keeps running while the next is prepared.
 */
internal class ServedVideo(
    val url: String,
    val mimeType: String,
    private val owner: Any,
    private val proxy: VideoCacheProxy?,
    private val fileServer: DlnaFileServer?,
) {
    fun stop() {
        fileServer?.stop()
        proxy?.stop()
        SourceServerLeases.release(owner)
    }
}

/** Puts videos on the LAN: local files through a file server, online ones through the cache proxy. */
internal class DlnaVideoServer(context: Context) {

    private val appContext = context.applicationContext
    private val hlsFormatProbe by lazy { HlsFormatProbe(appContext.appGraph.networkHelper.client) }

    /** Whether a renderer can be given [video]: an online or local video, or one a source serves itself. */
    fun canServe(video: Video): Boolean = Uri.parse(video.videoUrl).scheme in CASTABLE_SCHEMES || video.usesHttpServer()

    /**
     * Starts serving [video]. The caller owns the result and must [ServedVideo.stop] it.
     *
     * @throws IllegalStateException when the phone has no LAN address or the link can't be proxied.
     */
    suspend fun serve(video: Video, source: AnimeHttpSource?): ServedVideo {
        val address = checkNotNull(CastVideoUrl.localIpAddress(appContext))
        val uri = Uri.parse(video.videoUrl)
        return if (uri.scheme == "content" || uri.scheme == "file") {
            serveFile(address, uri)
        } else {
            serveOnline(address, video, source)
        }
    }

    private suspend fun serveFile(address: String, uri: Uri): ServedVideo {
        val server = withContext(Dispatchers.IO) { DlnaFileServer(address, appContext.contentResolver, uri) }
        server.start(SOCKET_READ_TIMEOUT, true)
        return ServedVideo(server.url, server.mimeType, owner = Any(), proxy = null, fileServer = server)
    }

    private suspend fun serveOnline(address: String, video: Video, source: AnimeHttpSource?): ServedVideo {
        val owner = Any()
        val lanProxy = VideoCacheProxy.newLanProxy(appContext, address, DlnaContentFeatures::responseHeaders)
        try {
            val playable = checkNotNull(CastVideoUrl.withSourceServer(video, source, owner))
            val headers = playable.headers ?: source?.headers
            val videoUrl = checkNotNull(lanProxy.proxyUrl(playable.videoUrl, requiredHeaders = headers))
            val audioTracks = withContext(Dispatchers.IO) { hlsFormatProbe.separateAudioOf(playable, videoUrl) }
            val url = lanProxy.playlistWithAudio(videoUrl, audioTracks, headers) ?: videoUrl
            // Some hosters label playlists as video/mp4 or octet-stream; the link itself is more reliable.
            val mimeType = if (playable.videoUrl.contains(".m3u8")) HLS_MIME_TYPE else DlnaClient.contentType(url)
            return ServedVideo(url, mimeType, owner, lanProxy, fileServer = null)
        } catch (e: Exception) {
            lanProxy.stop()
            SourceServerLeases.release(owner)
            throw e
        }
    }

    private companion object {
        val CASTABLE_SCHEMES = setOf("content", "file", "http", "https")
    }
}

private const val HLS_MIME_TYPE = "application/vnd.apple.mpegurl"
