package eu.kanade.tachiyomi.ui.player.cast

import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import kotlin.math.abs

/**
 * The speed chosen for cast devices. Receivers start every media at 1x, so it is sent with each
 * load and set again when a queue moves on to its next item.
 */
class CastPlaybackSpeed(private val preferences: PlayerPreferences) {

    private var lastItemId = MediaQueueItem.INVALID_ITEM_ID

    val current: Float get() = preferences.castPlaybackSpeed().get()

    fun choose(client: RemoteMediaClient, speed: Float) {
        preferences.castPlaybackSpeed().set(speed)
        client.setPlaybackRate(speed.toDouble())
    }

    /** Sets the chosen speed on media the device started without it. */
    fun onStatusUpdated(client: RemoteMediaClient) {
        val status = client.mediaStatus ?: return
        if (status.playerState != MediaStatus.PLAYER_STATE_PLAYING) return
        if (status.currentItemId == lastItemId) return
        lastItemId = status.currentItemId
        val speed = current
        if (abs(status.playbackRate - speed) > 0.01) client.setPlaybackRate(speed.toDouble())
    }

    companion object {
        // Google Cast takes 0.5x to 2x only (MediaLoadOptions.PLAYBACK_RATE_MIN and PLAYBACK_RATE_MAX).
        val SPEEDS = listOf(0.5f, 0.75f, 0.9f, 1f, 1.1f, 1.25f, 1.5f, 1.75f, 2f)
    }
}
