package eu.kanade.tachiyomi.ui.watchparty.cast

import android.content.Context
import android.os.SystemClock
import com.google.android.gms.cast.MediaSeekOptions
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import eu.kanade.tachiyomi.ui.player.cast.CastProgressSync
import eu.kanade.tachiyomi.ui.player.cast.awaitResult
import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.PlayerState
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastController
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastState
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaPlayback
import mihon.app.di.appGraph

/** The device in use, in the same order as the cast controls. */
internal fun connectedCastRemote(context: Context): CastRemote? {
    val graph = context.appGraph
    if (graph.directCastController.state.value?.phase == DirectCastState.Phase.CONNECTED) {
        return DirectCastRemote(graph.directCastController)
    }
    if (graph.dlnaPlayback.state.value.renderer != null) return DlnaRemote(graph.dlnaPlayback)
    // Google Cast needs Google Play services, which some devices lack.
    val client = runCatching { CastContext.getSharedInstance(context).sessionManager.currentCastSession }.getOrNull()
        ?.takeIf { it.isConnected }?.remoteMediaClient
    return client?.let { GoogleCastRemote(it) }
}

private data class DirectCastRemote(private val controller: DirectCastController) : CastRemote {
    override val canChangeSpeed = true

    override fun video(): CastedVideo? {
        val state = controller.state.value ?: return null
        val media = state.media?.takeIf { it.playerState != PlayerState.IDLE } ?: return null
        return CastedVideo(
            episodeId = CastProgressSync.episodeId(media.customData) ?: return null,
            positionMillis = (state.estimatedPositionSeconds(System.currentTimeMillis()) * MILLIS).toLong(),
            durationMillis = media.durationSeconds?.let { (it * MILLIS).toLong() }?.takeIf { it > 0 } ?: return null,
            isPlaying = media.playerState != PlayerState.PAUSED,
            isLoading = media.playerState != PlayerState.PAUSED && media.playerState != PlayerState.PLAYING,
            speed = media.playbackRate.toFloat(),
        )
    }

    override suspend fun setPlaying(isPlaying: Boolean) {
        val session = controller.session.value ?: return
        if (isPlaying) session.play() else session.pause()
    }

    override suspend fun seekTo(positionMillis: Long) {
        controller.session.value?.seek(positionMillis / MILLIS)
    }

    override suspend fun setSpeed(speed: Float) {
        controller.session.value?.setPlaybackRate(speed.toDouble())
    }
}

private data class GoogleCastRemote(private val client: RemoteMediaClient) : CastRemote {
    override val canChangeSpeed = true

    override fun video(): CastedVideo? {
        val status = client.mediaStatus ?: return null
        if (status.playerState in NOTHING_LOADED) return null
        return CastedVideo(
            episodeId = CastProgressSync.episodeId(client) ?: return null,
            positionMillis = client.approximateStreamPosition,
            durationMillis = client.streamDuration.takeIf { it > 0 } ?: return null,
            isPlaying = status.playerState != MediaStatus.PLAYER_STATE_PAUSED,
            isLoading = status.playerState == MediaStatus.PLAYER_STATE_BUFFERING ||
                status.playerState == MediaStatus.PLAYER_STATE_LOADING,
            speed = status.playbackRate.toFloat(),
        )
    }

    override suspend fun setPlaying(isPlaying: Boolean) {
        (if (isPlaying) client.play() else client.pause()).awaitResult()
    }

    override suspend fun seekTo(positionMillis: Long) {
        client.seek(MediaSeekOptions.Builder().setPosition(positionMillis).build()).awaitResult()
    }

    override suspend fun setSpeed(speed: Float) {
        client.setPlaybackRate(speed.toDouble()).awaitResult()
    }

    private companion object {
        val NOTHING_LOADED = setOf(MediaStatus.PLAYER_STATE_IDLE, MediaStatus.PLAYER_STATE_UNKNOWN)
    }
}

private data class DlnaRemote(private val playback: DlnaPlayback) : CastRemote {
    override val canChangeSpeed = false

    override fun video(): CastedVideo? {
        val state = playback.state.value
        val isPaused = state.transportState == "PAUSED_PLAYBACK"
        if (!state.hasActiveVideo || (!state.busy && !isPaused && state.transportState !in MOVING)) return null
        return CastedVideo(
            episodeId = state.queue.current?.episodeId ?: return null,
            positionMillis = (state.positionAt(SystemClock.elapsedRealtime()) * MILLIS).toLong(),
            durationMillis = (state.durationSeconds * MILLIS).toLong().takeIf { it > 0 } ?: return null,
            isPlaying = !isPaused,
            isLoading = state.busy || state.transportState == "TRANSITIONING",
        )
    }

    override suspend fun setPlaying(isPlaying: Boolean) = playback.setPlaying(isPlaying)

    override suspend fun seekTo(positionMillis: Long) = playback.seekTo(positionMillis / MILLIS)

    override suspend fun setSpeed(speed: Float) = Unit

    private companion object {
        val MOVING = setOf("PLAYING", "TRANSITIONING")
    }
}

private const val MILLIS = 1000.0
