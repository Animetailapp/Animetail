package eu.kanade.tachiyomi.ui.player.cast.direct

import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.MediaStatus
import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.PlayerState
import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.ReceiverStatus

/**
 * 1:1 desktop port of Android's `DirectCastState`.
 */
data class DirectCastState(
    val phase: Phase = Phase.CONNECTING,
    val appSessionId: String? = null,
    val transportId: String? = null,
    val media: MediaStatus? = null,
    val mediaUpdatedAtMs: Long = 0,
    val volumeLevel: Double? = null,
    val muted: Boolean = false,
    val endReason: String? = null,
) {
    enum class Phase { CONNECTING, CONNECTED, ENDED }

    val isPlaying: Boolean get() = media?.playerState == PlayerState.PLAYING
    val isFinished: Boolean get() = media?.playerState == PlayerState.IDLE && media.idleReason == "FINISHED"
    val wasCancelled: Boolean get() = media?.playerState == PlayerState.IDLE && media.idleReason == "CANCELLED"
    val failed: Boolean get() = media?.playerState == PlayerState.IDLE && media.idleReason == "ERROR"

    fun estimatedPositionSeconds(nowMs: Long): Double {
        val media = media ?: return 0.0
        val elapsed = if (media.playerState == PlayerState.PLAYING) {
            (nowMs - mediaUpdatedAtMs).coerceAtLeast(0) / 1000.0 * media.playbackRate
        } else {
            0.0
        }
        val position = media.currentTimeSeconds + elapsed
        return media.durationSeconds?.let { position.coerceAtMost(it) } ?: position
    }

    fun onAppJoined(app: CastV2Protocol.RunningApp): DirectCastState =
        copy(phase = Phase.CONNECTED, appSessionId = app.sessionId, transportId = app.transportId)

    fun onReceiverStatus(status: ReceiverStatus): DirectCastState {
        val withVolume = copy(volumeLevel = status.volumeLevel ?: volumeLevel, muted = status.muted ?: muted)
        val sessionId = appSessionId ?: return withVolume
        return if (status.applications.none { it.sessionId == sessionId }) {
            withVolume.ended("The receiver closed the cast session")
        } else {
            withVolume
        }
    }

    fun onMediaStatus(statuses: List<MediaStatus>, nowMs: Long): DirectCastState {
        val next = statuses.firstOrNull { it.mediaSessionId == media?.mediaSessionId }
            ?: statuses.lastOrNull()
            ?: return copy(media = null, mediaUpdatedAtMs = nowMs)
        val previous = media?.takeIf {
            it.mediaSessionId == next.mediaSessionId &&
                (next.contentId == null || it.contentId == null || next.contentId == it.contentId)
        }
        val merged = if (previous == null) {
            next
        } else {
            next.copy(
                durationSeconds = next.durationSeconds ?: previous.durationSeconds,
                title = next.title ?: previous.title,
                subtitle = next.subtitle ?: previous.subtitle,
                imageUrl = next.imageUrl ?: previous.imageUrl,
                customData = next.customData ?: previous.customData,
                contentId = next.contentId ?: previous.contentId,
            )
        }
        return copy(media = merged, mediaUpdatedAtMs = nowMs)
    }

    fun ended(reason: String): DirectCastState =
        if (phase == Phase.ENDED) this else copy(phase = Phase.ENDED, endReason = reason)
}
