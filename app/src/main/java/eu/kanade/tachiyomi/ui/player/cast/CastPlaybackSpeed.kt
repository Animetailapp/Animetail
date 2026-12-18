package eu.kanade.tachiyomi.ui.player.cast

import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import kotlin.math.abs

/**
 * The speed chosen for cast devices. It lasts for the episode it was chosen on: the next one starts
 * at 1x unless the user remembers the speed. Receivers start every media at 1x, so it is sent with
 * each load and set again when a queue moves on to its next item.
 */
class CastPlaybackSpeed(private val preferences: PlayerPreferences) {

    private var playingEpisode: Any? = null
    private var pendingOnReceiver = false

    val current: Float get() = preferences.castPlaybackSpeed().get()

    fun choose(client: RemoteMediaClient, speed: Float) {
        preferences.castPlaybackSpeed().set(speed)
        client.setPlaybackRate(speed.toDouble())
    }

    /** Goes back to 1x unless the user keeps the cast speed. */
    fun startOver() {
        if (!preferences.castRememberSpeed().get()) preferences.castPlaybackSpeed().delete()
    }

    /** The speed [media] is loaded at in place of what [client] plays: a different episode starts over. */
    fun forLoad(client: RemoteMediaClient, media: MediaInfo?): Double {
        if (episodeOf(client.mediaInfo) != episodeOf(media)) startOver()
        return current.toDouble()
    }

    /** Starts each new episode over and sets the speed on media the device started without it. */
    fun onStatusUpdated(client: RemoteMediaClient) {
        val status = client.mediaStatus ?: return
        if (status.playerState == MediaStatus.PLAYER_STATE_IDLE) return
        val episode = episodeOf(client.mediaInfo)
        if (episode != playingEpisode) {
            playingEpisode = episode
            pendingOnReceiver = true
            startOver()
        }
        if (!pendingOnReceiver || status.playerState != MediaStatus.PLAYER_STATE_PLAYING) return
        pendingOnReceiver = false
        val speed = current
        if (abs(status.playbackRate - speed) > 0.01) client.setPlaybackRate(speed.toDouble())
    }

    // Another quality or a fresh link of the same episode is still that episode.
    private fun episodeOf(media: MediaInfo?): Any? =
        media?.let { CastProgressSync.episodeId(it.customData) ?: it.contentId }

    companion object {
        // Google Cast takes 0.5x to 2x only (MediaLoadOptions.PLAYBACK_RATE_MIN and PLAYBACK_RATE_MAX).
        val SPEEDS = listOf(0.5f, 0.75f, 0.9f, 1f, 1.1f, 1.25f, 1.5f, 1.75f, 2f)
    }
}
