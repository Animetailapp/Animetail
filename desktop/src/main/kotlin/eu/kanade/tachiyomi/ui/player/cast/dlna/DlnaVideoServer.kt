package eu.kanade.tachiyomi.ui.player.cast.dlna

import com.animetail.desktop.player.LanStreamRelay
import eu.kanade.tachiyomi.animesource.model.Video
import okhttp3.Headers.Companion.toHeaders

/**
 * Pure JVM DLNA video HTTP proxy wrapper matching Android's `DlnaVideoServer`.
 */
class DlnaVideoServer(private val relay: LanStreamRelay = LanStreamRelay()) {
    fun serve(
        remoteUrl: String,
        headers: Map<String, String> = emptyMap(),
        title: String = "",
        port: Int = 0,
    ): Result<String> = relay.start(
        video = Video(
            videoUrl = remoteUrl,
            videoTitle = title,
            headers = headers.takeIf { it.isNotEmpty() }?.toHeaders(),
        ),
        preferredPort = port,
    )

    fun stop() {
        relay.stop()
    }
}
