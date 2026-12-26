package eu.kanade.presentation.entries.anime.components.cast

import com.animetail.desktop.player.CastQueueItem

data class CastSendState(
    val queue: List<CastQueueItem> = emptyList(),
    val isSending: Boolean = false,
    val error: String? = null,
)
