package eu.kanade.tachiyomi.data.watchparty.sharing

import android.content.Context
import eu.kanade.tachiyomi.data.watchparty.PlayedVideo
import eu.kanade.tachiyomi.ui.player.cache.isLoopbackUrl
import eu.kanade.tachiyomi.ui.player.cast.CastVideoUrl

/**
 * Gives the video of the host to a computer of its network, where another player opens it. Whoever has the link can
 * watch it until the room closes, as those players can't enter the room.
 */
internal class ComputerVideo(private val context: Context) {
    private var server: PartyVideoServer? = null
    private var address: String? = null
    private var isClosed = false

    /** @return null when there is no local network, or the video can't be relayed. */
    @Synchronized
    fun linkTo(played: PlayedVideo): String? {
        val current = CastVideoUrl.localIpAddress(context)
        if (isClosed || current == null) return null
        if (current != address) {
            server?.stop()
            server = PartyVideoServer(context, current)
            address = current
        }
        return server?.share(played.video, played.source)?.let { "http://$current:${it.port}${it.path}" }
    }

    @Synchronized
    fun close() {
        isClosed = true
        server?.stop()
    }
}

/** Where the source has it, or null when it's in this device. Its server may ask for more than the link. */
internal val PlayedVideo.onlineLink: String?
    get() = video.videoUrl.takeIf { url ->
        (url.startsWith("https://") || url.startsWith("http://")) && !url.isLoopbackUrl() && !video.usesHttpServer()
    }
