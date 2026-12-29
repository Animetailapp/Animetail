package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import aniyomi.core.common.torrent.TorrentFileIndex
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.MediaTrack
import com.google.android.gms.common.images.WebImage
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.util.LocalFileRegistry
import eu.kanade.tachiyomi.util.LocalHttpServer
import eu.kanade.tachiyomi.util.LocalHttpServerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import logcat.LogPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.util.system.logcat
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket

/** What a cast device shows about the episode it plays. */
data class CastEpisodeInfo(
    val episodeId: Long?,
    val source: AnimeSource?,
    val animeTitle: String,
    val episodeName: String,
    val artwork: CastArtwork?,
)

/** Builds the media sent to cast devices, serving downloads and torrents over the LAN. */
class CastMediaBuilder(context: Context) {

    private val context = context.applicationContext
    private val appGraph by lazy { this.context.appGraph }
    private val prefserver get() = appGraph.localHttpServerHolder
    private val port by lazy { prefserver.port().get() }
    private val torrentServerApi get() = appGraph.torrentServerApi
    private val torrentServerUtils get() = appGraph.torrentServerUtils
    private val hlsFormatProbe by lazy { HlsFormatProbe(appGraph.networkHelper.client) }

    suspend fun buildMediaInfo(video: Video, episode: CastEpisodeInfo): MediaInfo = withContext(Dispatchers.IO) {
        var videoUrl = video.videoUrl
        val source = episode.source as? AnimeHttpSource
        var audioIsJoined = false
        logcat(LogPriority.DEBUG) { "Video URL: $videoUrl" }

        videoUrl = when {
            // Downloads are content:// or file:// URIs, which the receiver cannot open.
            videoUrl.startsWith("content://") || videoUrl.startsWith("file:") ->
                formatUrlForCast(getLocalServerUrl(videoUrl))

            videoUrl.startsWith(
                "magnet",
            ) ||
                videoUrl.endsWith(".torrent") -> formatUrlForCast(torrentLinkHandler(videoUrl, video.videoTitle))

            else -> {
                val proxiedUrl = CastVideoUrl.proxied(context, video, source)
                val urlWithAudio = proxiedUrl?.let { withSeparateAudio(it, video, source) }
                audioIsJoined = urlWithAudio != null
                urlWithAudio ?: proxiedUrl ?: formatUrlForCast(videoUrl)
            }
        }

        val contentType = when {
            HLS_EXTENSION in videoUrl -> HLS_CONTENT_TYPE
            videoUrl.contains(".mpd") -> "application/dash+xml"
            else -> "video/mp4"
        }

        MediaInfo.Builder(videoUrl)
            .setContentType(contentType)
            .setStreamType(MediaInfo.STREAM_TYPE_BUFFERED)
            .apply {
                if (contentType == HLS_CONTENT_TYPE) {
                    val formats = hlsFormatProbe.formatsOf(videoUrl)
                    setHlsSegmentFormat(formats.audio)
                    setHlsVideoSegmentFormat(formats.video)
                }
            }
            .addMetadata(episode, artworkUrl(episode.artwork))
            .addTracks(video, listsAudio = !audioIsJoined)
            // No duration: the local player's may belong to another video (another quality or server, or
            // the previous episode), and a longer one made forward seeks near the end overshoot it.
            .setCustomData(CastProgressSync.episodeData(episode.episodeId, episode.source?.id))
            .build()
    }

    // Some hosters serve the sound in a playlist of its own, and a receiver that gets it as a track next to the
    // video plays it silent, so both go in one stream.
    private fun withSeparateAudio(videoUrl: String, video: Video, source: AnimeHttpSource?): String? {
        val audioTracks = video.audioTracks.filter { HLS_EXTENSION in it.url }
        if (audioTracks.isEmpty() || HLS_EXTENSION !in video.videoUrl) return null
        if (!hlsFormatProbe.isMediaPlaylist(videoUrl)) return null
        return CastVideoUrl.withAudio(context, videoUrl, video.copy(audioTracks = audioTracks), source)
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
        return torrentServerUtils.getTorrentPlayLink(currentTorrent, TorrentFileIndex.OriginalOrder(index), quality)
    }

    private fun MediaInfo.Builder.addMetadata(episode: CastEpisodeInfo, artworkUrl: String?): MediaInfo.Builder {
        val metadata = MediaMetadata(MediaMetadata.MEDIA_TYPE_MOVIE).apply {
            putString(MediaMetadata.KEY_TITLE, episode.animeTitle)
            putString(MediaMetadata.KEY_SUBTITLE, episode.episodeName)
            artworkUrl?.let { addImage(WebImage(Uri.parse(it))) }
        }
        return setMetadata(metadata)
    }

    // Custom covers and those of local anime are files on the phone, out of the device's reach.
    private suspend fun artworkUrl(artwork: CastArtwork?): String? = when (artwork) {
        null -> null

        is CastArtwork.Web -> artwork.url

        is CastArtwork.OnDevice -> getLocalServerUrl(artwork.uri, imageMimeType(artwork.uri)) +
            artwork.version.takeIf { it > 0 }?.let { "?v=$it" }.orEmpty()
    }

    private fun MediaInfo.Builder.addTracks(video: Video, listsAudio: Boolean): MediaInfo.Builder {
        val subtitleTracks = video.subtitleTracks.mapIndexed { trackIndex, sub ->
            val formattedUrl = formatUrlForCast(sub.url)
            logcat(LogPriority.DEBUG) { "Subtitle URL: $formattedUrl" }
            MediaTrack.Builder(trackIndex.toLong(), MediaTrack.TYPE_TEXT)
                .setContentId(formattedUrl)
                .setSubtype(MediaTrack.SUBTYPE_SUBTITLES)
                .setName(sub.lang)
                .build()
        }

        val audioTracks = video.audioTracks.takeIf { listsAudio }.orEmpty().mapIndexed { trackIndex, audio ->
            val formattedUrl = formatUrlForCast(audio.url)
            MediaTrack.Builder((subtitleTracks.size + trackIndex).toLong(), MediaTrack.TYPE_AUDIO)
                .setContentId(formattedUrl)
                .setName(audio.lang)
                .setContentType("application/x-mpegURL")
                .build()
        }

        return setMediaTracks(subtitleTracks + audioTracks)
    }

    // Custom covers are stored without an extension, so the type has to come from the image itself.
    private fun imageMimeType(uri: String): String? = runCatching {
        context.contentResolver.openInputStream(Uri.parse(uri))?.use { stream ->
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeStream(stream, null, bounds)
            bounds.outMimeType
        }
    }.getOrNull()

    private suspend fun getLocalServerUrl(contentUri: String, mimeType: String? = null): String {
        val token = LocalFileRegistry.shared.register(contentUri, mimeType)
        LocalHttpServerService.start(context)
        // The service starts its server asynchronously; a device asking for the file before it
        // listens fails the load (status 2100), so the URL is only handed out once it answers.
        if (!awaitLocalServer()) logcat(LogPriority.WARN) { "Local server for casting isn't listening yet" }
        val ip = getLocalIpAddress()
        return "http://$ip:$port${LocalHttpServer.FILE_PATH}/$token"
    }

    private suspend fun awaitLocalServer(): Boolean {
        val serverPort = port.toIntOrNull() ?: return false
        repeat(LOCAL_SERVER_ATTEMPTS) {
            val listening = try {
                Socket().use { it.connect(InetSocketAddress(LOOPBACK, serverPort), LOCAL_SERVER_POLL_MS.toInt()) }
                true
            } catch (_: IOException) {
                false
            }
            if (listening) return true
            delay(LOCAL_SERVER_POLL_MS)
        }
        return false
    }

    private fun getLocalIpAddress(): String = CastVideoUrl.localIpAddress(context) ?: LOOPBACK
}

private const val LOOPBACK = "127.0.0.1"
private const val LOCAL_SERVER_ATTEMPTS = 30
private const val LOCAL_SERVER_POLL_MS = 100L

private const val HLS_EXTENSION = ".m3u8"
private const val HLS_CONTENT_TYPE = "application/x-mpegURL"
