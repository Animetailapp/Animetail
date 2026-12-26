package eu.kanade.tachiyomi.ui.player.cast.dlna

import com.animetail.desktop.player.LanStreamRelay
import eu.kanade.tachiyomi.animesource.model.Video
import java.io.File

/**
 * Pure JVM DLNA local file relay wrapper matching Android's `DlnaFileServer`.
 */
class DlnaFileServer(private val relay: LanStreamRelay = LanStreamRelay()) {
    fun serve(file: File, port: Int = 0): Result<String> =
        relay.start(
            video = Video(videoUrl = file.absolutePath, videoTitle = file.name),
            preferredPort = port,
        )

    fun stop() {
        relay.stop()
    }
}
