package eu.kanade.tachiyomi.ui.player.cast.direct

import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.MediaStatus
import eu.kanade.tachiyomi.ui.player.cast.direct.CastV2Protocol.PlayerState

/** How far the video loaded last got, which a receiver that stopped or went away no longer tells. */
internal class DirectCastProgress {

    private var contentId: String? = null

    var positionSeconds = 0.0
        private set

    var durationSeconds: Double? = null
        private set

    fun onLoad(contentId: String?, startSeconds: Double) {
        this.contentId = contentId
        positionSeconds = startSeconds
        durationSeconds = null
    }

    fun onStatus(media: MediaStatus) {
        if (contentId != null && media.contentId != null && media.contentId != contentId) return
        // Receivers report 0 while they load or buffer the start position.
        if (media.playerState != PlayerState.PLAYING && media.playerState != PlayerState.PAUSED) return
        positionSeconds = media.currentTimeSeconds
        durationSeconds = media.durationSeconds ?: durationSeconds
    }

    /** The video played to its end, so playing it again starts it over. */
    fun onFinished() {
        positionSeconds = 0.0
    }
}
