package eu.kanade.tachiyomi.ui.player

import com.animetail.desktop.player.EmbeddedMpvEngine

/**
 * Pure JVM desktop player session host matching Android's `PlayerActivity`.
 */
class PlayerActivity(
    val viewModel: PlayerViewModel = PlayerViewModel(),
    val mpvView: AniyomiMPVView = AniyomiMPVView(EmbeddedMpvEngine()),
    val castManager: CastManager = CastManager(),
    val layoutObserver: PlayerWindowLayoutObserver = PlayerWindowLayoutObserver(),
) {
    val observer: PlayerObserver = PlayerObserver(
        onPlayState = { playing -> viewModel.setPaused(!playing) },
        onError = { message -> viewModel.setError(message) },
    )

    fun togglePlayPause() {
        mpvView.playPause()
    }

    fun seekBy(deltaSeconds: Double) {
        mpvView.seekBy(deltaSeconds)
    }

    fun release() {
        mpvView.stop()
    }
}
