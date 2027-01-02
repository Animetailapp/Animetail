package eu.kanade.tachiyomi.ui.player.cast

import android.os.SystemClock
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * The speed chosen for cast devices. It lasts for the episode it was chosen on: the next one starts
 * at 1x unless the user remembers the speed. Receivers start every media at 1x, so it is sent with
 * each load and set again when a queue moves on to its next item.
 */
class CastPlaybackSpeed(private val preferences: PlayerPreferences) {

    private var playingEpisode: Any? = null
    private var pendingOnReceiver = false
    private var check: Job? = null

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

    /**
     * Starts each new episode over and sends its speed as soon as it plays, whatever speed the device
     * reports. Checking that it's applied goes on in [scope].
     */
    fun onStatusUpdated(client: RemoteMediaClient, scope: CoroutineScope) {
        val status = client.mediaStatus ?: return
        if (status.playerState == MediaStatus.PLAYER_STATE_IDLE) return
        // Some statuses come without the media, which isn't a change of episode
        val episode = episodeOf(client.mediaInfo) ?: return
        if (episode != playingEpisode) {
            playingEpisode = episode
            pendingOnReceiver = true
            check?.cancel()
            startOver()
        }
        if (!pendingOnReceiver || status.playerState != MediaStatus.PLAYER_STATE_PLAYING) return
        pendingOnReceiver = false
        val speed = current
        check = scope.launch(Dispatchers.Main) { ensureSpeed(client, episode, speed) }
    }

    private suspend fun ensureSpeed(client: RemoteMediaClient, episode: Any?, speed: Float) = ensureSpeed(
        speed = speed.toDouble(),
        nowMs = SystemClock::elapsedRealtime,
        position = {
            client.requestStatus().awaitResult()
            client.mediaStatus
                ?.takeIf { it.playerState == MediaStatus.PLAYER_STATE_PLAYING }
                ?.let { it.streamPosition / 1000.0 }
        },
        setSpeed = { rate ->
            // Another speed or episode may have been chosen while measuring
            if (speed == current && episodeOf(client.mediaInfo) == episode) client.setPlaybackRate(rate).awaitResult()
        },
    )

    // Another quality or a fresh link of the same episode is still that episode.
    private fun episodeOf(media: MediaInfo?): Any? =
        media?.let { CastProgressSync.episodeId(it.customData) ?: it.contentId }

    companion object {
        // Google Cast takes 0.5x to 2x only (MediaLoadOptions.PLAYBACK_RATE_MIN and PLAYBACK_RATE_MAX).
        val SPEEDS = listOf(0.5f, 0.75f, 0.9f, 1f, 1.1f, 1.25f, 1.5f, 1.75f, 2f)
    }
}
