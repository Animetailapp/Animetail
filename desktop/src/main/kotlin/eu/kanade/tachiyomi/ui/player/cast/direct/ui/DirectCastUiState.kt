package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import com.animetail.desktop.player.CastPlaybackStatus
import eu.kanade.tachiyomi.ui.player.cast.components.queue.CastQueueSnapshot

/**
 * Pure JVM UI state for the Direct Cast screen matching Android's `DirectCastUiState`.
 */
data class DirectCastUiState(
    val deviceName: String = "",
    val mediaTitle: String = "",
    val mediaSubtitle: String? = null,
    val imageUrl: String? = null,
    val status: CastPlaybackStatus = CastPlaybackStatus.DISCONNECTED,
    val positionSeconds: Double = 0.0,
    val durationSeconds: Double = 0.0,
    val volume: Float = 1f,
    val muted: Boolean = false,
    val speed: Float = 1f,
    val queue: CastQueueSnapshot = CastQueueSnapshot(),
)
