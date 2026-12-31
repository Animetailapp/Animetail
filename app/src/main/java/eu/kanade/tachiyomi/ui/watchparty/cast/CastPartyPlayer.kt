package eu.kanade.tachiyomi.ui.watchparty.cast

import android.os.SystemClock
import eu.kanade.tachiyomi.data.watchparty.PartyPlayer
import eu.kanade.tachiyomi.data.watchparty.PlayedVideo
import eu.kanade.tachiyomi.data.watchparty.PlayerSnapshot
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import kotlin.math.abs

/**
 * Lets the watch party see and move what a cast device plays. Each jump makes it load again, so they go as far as the
 * device will be when it plays again.
 */
internal class CastPartyPlayer(
    private val scope: CoroutineScope,
    private val remote: CastRemote,
    private val onOpen: (PartyEpisode.Found) -> Unit,
) : PartyPlayer {
    private val commands = CastCommands()
    private var askedSpeed: Float? = null
    private var speedAskedAtMillis = 0L

    /** The one the room was told about. Another one is unknown to it until its name is. */
    var episodeId: Long? = null

    override val isCasting = true
    override val canChangeSpeed = remote.canChangeSpeed

    private fun current(): CastedVideo? = remote.video()
        ?.takeIf { it.episodeId == episodeId }
        ?.let { commands.settle(it, SystemClock.elapsedRealtime()) }

    override fun snapshot(): PlayerSnapshot? = current()?.run {
        PlayerSnapshot(positionMillis, isPlaying, isLoading, speed, durationMillis)
    }

    /** The device has it, not this one. */
    override fun video(): PlayedVideo? = null

    override fun setPlaying(isPlaying: Boolean) {
        val now = current() ?: return
        commands.onPlaying(isPlaying, now, SystemClock.elapsedRealtime())
        tell { setPlaying(isPlaying) }
    }

    override fun seekTo(positionMillis: Long) {
        val now = current() ?: return
        if (!now.isPlaying && abs(positionMillis - now.positionMillis) < PAUSED_TOLERANCE_MILLIS) return
        val lead = if (now.isPlaying) commands.leadMillis else 0
        val target = (positionMillis + lead).coerceIn(0, now.durationMillis)
        commands.onSeek(target, now, SystemClock.elapsedRealtime())
        tell { seekTo(target) }
    }

    override fun setSpeed(speed: Float) {
        if (!canChangeSpeed || current()?.speed == speed) return
        val nowMillis = SystemClock.elapsedRealtime()
        // The room insists every moment until the device tells its new speed, which some never do.
        if (speed == askedSpeed && nowMillis - speedAskedAtMillis < SPEED_ANSWER_MILLIS) return
        askedSpeed = speed
        speedAskedAtMillis = nowMillis
        tell { setSpeed(speed) }
    }

    override fun open(episode: PartyEpisode.Found): Boolean {
        onOpen(episode)
        return true
    }

    private fun tell(command: suspend CastRemote.() -> Unit) {
        scope.launch {
            try {
                remote.command()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logcat(LogPriority.WARN, e) { "The cast device didn't follow the watch party" }
            }
        }
    }

    private companion object {
        const val PAUSED_TOLERANCE_MILLIS = 2_000L
        const val SPEED_ANSWER_MILLIS = 10_000L
    }
}
