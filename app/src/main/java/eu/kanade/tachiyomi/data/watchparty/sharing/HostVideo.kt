package eu.kanade.tachiyomi.data.watchparty.sharing

import eu.kanade.tachiyomi.data.watchparty.connection.VideoTunnel
import eu.kanade.tachiyomi.data.watchparty.room.HostMessage
import eu.kanade.tachiyomi.data.watchparty.room.SharedTrack
import eu.kanade.tachiyomi.ui.player.network.NetworkStreamRequest
import okhttp3.HttpUrl

/** Whether this participant can get the video from the device of the host. */
sealed interface HostVideo {
    data object NotAsked : HostVideo

    /** The host hasn't answered yet, or hasn't opened the video. */
    data class Waiting(val opensWhenReady: Boolean) : HostVideo

    data object Refused : HostVideo

    /** @param fileSizeBytes null when the host plays it from the internet, so there is no file to keep. */
    data class Available(val request: NetworkStreamRequest, val fileSizeBytes: Long?) : HostVideo
}

/**
 * How to play it here, or null when it isn't valid.
 *
 * The message only brings ports and paths, and everything is read through the [VideoTunnel], so a room can't make its
 * participants open anything else.
 */
internal fun HostMessage.SharedVideo.toAvailable(title: String): HostVideo.Available? {
    val url = urlOf(port, path) ?: return null
    fun tracks(shared: List<SharedTrack>) = shared.mapNotNull { track ->
        urlOf(track.port, track.path)?.let { NetworkStreamRequest.NetworkTrack(it, track.language) }
    }
    return HostVideo.Available(
        request = NetworkStreamRequest(url, title, subtitles = tracks(subtitles), audios = tracks(audios)),
        fileSizeBytes = fileSizeBytes?.takeIf { it > 0 },
    )
}

private fun urlOf(port: Int, path: String): String? {
    if (port !in 1_024..65_535 || !path.startsWith("/")) return null
    return try {
        HttpUrl.Builder().scheme("http").host(VideoTunnel.VIDEO_ADDRESS).port(port).encodedPath(path).build().toString()
    } catch (e: IllegalArgumentException) {
        null
    }
}
