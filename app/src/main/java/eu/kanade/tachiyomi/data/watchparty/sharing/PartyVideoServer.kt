package eu.kanade.tachiyomi.data.watchparty.sharing

import android.content.Context
import eu.kanade.tachiyomi.animesource.model.Track
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.watchparty.connection.VideoTunnel
import eu.kanade.tachiyomi.data.watchparty.room.HostMessage
import eu.kanade.tachiyomi.data.watchparty.room.SharedTrack
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import eu.kanade.tachiyomi.ui.player.cast.CastVideoUrl
import eu.kanade.tachiyomi.util.LocalFileRegistry
import eu.kanade.tachiyomi.util.LocalHttpServer
import logcat.LogPriority
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import tachiyomi.core.common.util.system.logcat
import java.io.IOException

/**
 * Serves what the host plays. Unless it has another [address], only inside its device: those it lets watch get it
 * through the encrypted connections of the room, see [VideoTunnel].
 *
 * The device relays the video, so the link, its headers and the cookies of the host never leave it.
 */
internal class PartyVideoServer(
    private val context: Context,
    private val address: String = VideoTunnel.VIDEO_ADDRESS,
) {
    private val files = LocalFileRegistry()
    private var fileServer: LocalHttpServer? = null
    private var proxy: VideoCacheProxy? = null

    /** @return how to reach [video], or null when it can't be relayed, like a torrent. */
    @Synchronized
    fun share(video: Video, source: AnimeHttpSource?): HostMessage.SharedVideo? {
        val playable = CastVideoUrl.withSourceServer(video, source, this) ?: return null
        val headers = playable.headers ?: source?.headers
        val location = locationOf(playable.videoUrl, headers) ?: return null
        fun shared(tracks: List<Track>) = tracks.take(MAX_TRACKS).mapNotNull { track ->
            locationOf(track.url, headers)?.let { SharedTrack(it.port, it.path, track.lang) }
        }
        return HostMessage.SharedVideo(
            port = location.port,
            path = location.path,
            subtitles = shared(playable.subtitleTracks),
            audios = shared(playable.audioTracks),
            fileSizeBytes = location.sizeBytes,
        )
    }

    private class Location(val port: Int, val path: String, val sizeBytes: Long?)

    private fun locationOf(url: String, headers: Headers?): Location? = when {
        url.startsWith("http://") || url.startsWith("https://") -> relayed(url, headers)
        url.startsWith("content://") -> file(url)
        url.startsWith("file://") -> file(url)
        url.startsWith("/") -> file("file://$url")
        else -> null
    }

    private fun relayed(url: String, headers: Headers?): Location? {
        val running = proxy ?: VideoCacheProxy.newLanProxy(context, address, hidesUrls = true).also { proxy = it }
        val relayed = running.proxyUrl(url, requiredHeaders = headers)?.toHttpUrlOrNull() ?: return null
        return Location(relayed.port, relayed.encodedPath, sizeBytes = null)
    }

    private fun file(uri: String): Location? {
        val size = PartyFiles.sizeOf(context, uri) ?: return null
        val server = fileServer ?: startFileServer() ?: return null
        return Location(server.listeningPort, "${LocalHttpServer.FILE_PATH}/${files.register(uri)}", size)
    }

    // Any free port, as the one for casting may be in use by its own server.
    private fun startFileServer(): LocalHttpServer? = try {
        LocalHttpServer(port = "0", context.contentResolver, files, address).also {
            it.start(SOCKET_READ_TIMEOUT_MILLIS, true)
            fileServer = it
        }
    } catch (e: IOException) {
        logcat(LogPriority.WARN, e) { "The files of the watch party can't be shared" }
        null
    }

    @Synchronized
    fun stop() {
        CastVideoUrl.releaseSourceServer(this)
        fileServer?.stop()
        fileServer = null
        proxy?.stop()
        proxy = null
    }

    private companion object {
        const val SOCKET_READ_TIMEOUT_MILLIS = 3 * 60 * 1000
        const val MAX_TRACKS = 20
    }
}
