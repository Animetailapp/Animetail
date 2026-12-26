package eu.kanade.tachiyomi.ui.player

import com.animetail.desktop.player.EmbeddedMpvEngine
import com.animetail.desktop.player.EmbeddedPlaybackState

/**
 * Pure JVM desktop adapter matching Android's `AniyomiMPVView`, backed by [EmbeddedMpvEngine].
 */
class AniyomiMPVView(val engine: EmbeddedMpvEngine = EmbeddedMpvEngine()) {
    fun pollState(): EmbeddedPlaybackState = engine.pollState()
    fun playPause() = engine.togglePause()
    fun seekTo(seconds: Double) = engine.seekAbsolute(seconds)
    fun seekBy(deltaSeconds: Double) = engine.seekRelative(deltaSeconds)
    fun setSpeed(speed: Double) = engine.setSpeed(speed)
    fun setVolume(volume: Int) = engine.setVolume(volume)
    fun toggleMute() = engine.toggleMute()
    fun stop() = engine.destroy()
}
