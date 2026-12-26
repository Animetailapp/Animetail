package eu.kanade.tachiyomi.ui.player

import com.animetail.desktop.player.EmbeddedPlaybackState

/**
 * Pure JVM playback property observer matching Android's `PlayerObserver`.
 */
class PlayerObserver(
    private val onPosition: (positionSeconds: Double, durationSeconds: Double) -> Unit = { _, _ -> },
    private val onPlayState: (isPlaying: Boolean) -> Unit = {},
    private val onEof: () -> Unit = {},
    private val onError: (String) -> Unit = {},
) {
    private var lastEof = false
    private var lastErrorSeq = 0
    private var lastPlaying: Boolean? = null

    fun observe(state: EmbeddedPlaybackState) {
        if (state.fileLoaded) {
            onPosition(state.positionSeconds, state.durationSeconds)
        }
        if (lastPlaying != state.isPlaying) {
            lastPlaying = state.isPlaying
            onPlayState(state.isPlaying)
        }
        if (state.eofReached && !lastEof) {
            onEof()
        }
        lastEof = state.eofReached
        if (state.playbackErrorSeq != lastErrorSeq && !state.errorMessage.isNullOrBlank()) {
            lastErrorSeq = state.playbackErrorSeq
            onError(state.errorMessage)
        }
    }
}
