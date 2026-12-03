package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import android.content.Intent
import android.net.Uri
import aniyomi.core.common.torrent.TorrentServerApi
import aniyomi.core.common.torrent.TorrentServerUtils
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.MediaTrack
import com.google.android.gms.common.images.WebImage
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.util.LocalHttpServerHolder
import eu.kanade.tachiyomi.util.LocalHttpServerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import logcat.LogPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.util.system.logcat
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URLEncoder

/**
 * Builds what a cast receiver plays for a [Video]. It needs no player, so an episode can also be
 * sent to the receiver with the player closed.
 */
class CastMediaBuilder(private val context: Context) {

    /** What the receiver shows about the video, and the episode its progress is saved to. */
    data class Media(
        val title: String,
        val subtitle: String,
        val imageUrl: String?,
        val durationMs: Long,
        val episodeId: Long?,
        val source: AnimeSource?,
    )

    private val appGraph by lazy { context.applicationContext.appGraph }
    private val prefserver get() = appGraph.localHttpServerHolder
    private val port by lazy { prefserver.port().get() }
    private val torrentServerApi get() = appGraph.torrentServerApi
    private val torrentServerUtils get() = appGraph.torrentServerUtils

    suspend fun buildMediaInfo(video: Video, media: Media): MediaInfo = withContext(Dispatchers.IO) {
        var videoUrl = video.videoUrl
        logcat(LogPriority.DEBUG) { "Video URL: $videoUrl" }

        videoUrl = when {
            // Downloads are content:// or file:// URIs, which the receiver cannot open.
            videoUrl.startsWith("content://") || videoUrl.startsWith("file:") ->
                formatUrlForCast(getLocalServerUrl(videoUrl))

            videoUrl.startsWith(
                "magnet",
            ) ||
                videoUrl.endsWith(".torrent") -> formatUrlForCast(torrentLinkHandler(videoUrl, video.videoTitle))

            else -> CastVideoUrl.proxied(context, video, media.source as? AnimeHttpSource) ?: formatUrlForCast(videoUrl)
        }

        val contentType = when {
            videoUrl.contains(".m3u8") -> "application/x-mpegURL"
            videoUrl.contains(".mpd") -> "application/dash+xml"
            else -> "video/mp4"
        }

        MediaInfo.Builder(videoUrl)
            .setContentType(contentType)
            .setStreamType(MediaInfo.STREAM_TYPE_BUFFERED)
            .addMetadata(media)
            .addTracks(video)
            .setStreamDuration(media.durationMs)
            .setCustomData(CastProgressSync.episodeData(media.episodeId, media.source?.id))
            .build()
    }

    private fun formatUrlForCast(url: String): String {
        val ip = getLocalIpAddress()
        return url
            .replace("://localhost:", "://$ip:")
            .replace("://127.0.0.1:", "://$ip:")
            .replace("://localhost/", "://$ip/")
            .replace("://127.0.0.1/", "://$ip/")
    }

    private suspend fun torrentLinkHandler(videoUrl: String, quality: String): String {
        var index = 0

        if (videoUrl.startsWith("content://")) {
            val videoInputStream = context.contentResolver.openInputStream(Uri.parse(videoUrl))
                ?: throw IllegalStateException("Unable to open InputStream for content: $videoUrl")
            val torrent = torrentServerApi.uploadTorrent(videoInputStream, quality, false)
            return torrentServerUtils.getTorrentPlayLink(torrent, 0)
        }

        if (videoUrl.startsWith("magnet") && videoUrl.contains("index=")) {
            index = try {
                videoUrl.substringAfter("index=").substringBefore("&").toInt()
            } catch (e: NumberFormatException) {
                0
            }
        }

        val currentTorrent = torrentServerApi.addTorrent(videoUrl, quality, "", "", false)
        logcat(LogPriority.DEBUG) { "Torrent URL: $videoUrl" }
        return torrentServerUtils.getTorrentPlayLink(currentTorrent, index)
    }

    private fun MediaInfo.Builder.addMetadata(media: Media): MediaInfo.Builder {
        val metadata = MediaMetadata(MediaMetadata.MEDIA_TYPE_MOVIE).apply {
            putString(MediaMetadata.KEY_TITLE, media.title)
            putString(MediaMetadata.KEY_SUBTITLE, media.subtitle)
            media.imageUrl?.let { url ->
                addImage(WebImage(Uri.parse(url)))
            }
        }
        return setMetadata(metadata)
    }

    private fun MediaInfo.Builder.addTracks(video: Video): MediaInfo.Builder {
        val subtitleTracks = video.subtitleTracks.mapIndexed { trackIndex, sub ->
            val formattedUrl = formatUrlForCast(sub.url)
            logcat(LogPriority.DEBUG) { "Subtitle URL: $formattedUrl" }
            MediaTrack.Builder(trackIndex.toLong(), MediaTrack.TYPE_TEXT)
                .setContentId(formattedUrl)
                .setSubtype(MediaTrack.SUBTYPE_SUBTITLES)
                .setName(sub.lang)
                .build()
        }

        val audioTracks = video.audioTracks.mapIndexed { trackIndex, audio ->
            val formattedUrl = formatUrlForCast(audio.url)
            MediaTrack.Builder((subtitleTracks.size + trackIndex).toLong(), MediaTrack.TYPE_AUDIO)
                .setContentId(formattedUrl)
                .setName(audio.lang)
                .setContentType("application/x-mpegURL")
                .build()
        }

        return setMediaTracks(subtitleTracks + audioTracks)
    }

    private fun getLocalServerUrl(contentUri: String): String {
        context.startService(Intent(context, LocalHttpServerService::class.java))
        val ip = getLocalIpAddress()
        val encodedUri = URLEncoder.encode(contentUri, "UTF-8")
        return "http://$ip:$port/file?uri=$encodedUri"
    }

    private fun getLocalIpAddress(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val intf = interfaces.nextElement()
                val addresses = intf.inetAddresses
                while (addresses.hasMoreElements()) {
                    val addr = addresses.nextElement()
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        return addr.hostAddress ?: "127.0.0.1"
                    }
                }
            }
        } catch (ex: Exception) {
            logcat(LogPriority.DEBUG) { "Error getting local IP address" }
        }
        return "127.0.0.1"
    }
}
