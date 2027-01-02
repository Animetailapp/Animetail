package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.ui.player.PlayerPlaylist
import eu.kanade.tachiyomi.ui.player.cast.direct.DirectCastController
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import logcat.LogPriority
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.items.episode.interactor.GetEpisode
import tachiyomi.i18n.tail.TLMR

/**
 * Goes on with the playlist when the cast queue runs out, with either backend and whether or not
 * the player is open. The queue plays its next item by itself; when an episode ends with nothing
 * queued after it and the player's autoplay is on, the next episode of its playlist is sent here.
 * While the player is on screen with the episode being cast, it changes the episode itself, which
 * also sends it to the receiver. Behind another screen, like the cast controls, it stays where it is.
 *
 * Nothing is remembered from one episode or session to the next, so a session that ends leaves
 * nothing behind to mistake the next one for.
 */
@Inject
@SingleIn(AppScope::class)
class CastAutoplay(
    private val context: Context,
    private val directController: DirectCastController,
    private val playlist: PlayerPlaylist,
    private val getEpisode: GetEpisode,
    private val getAnime: GetAnime,
    private val playerPreferences: PlayerPreferences,
    private val watchPartyManager: WatchPartyManager,
) {

    /** The open player, which changes the episode it shows itself. */
    interface AttachedPlayer {
        /** The episode the player shows while it casts, or null when it is not casting. */
        val castingEpisodeId: Long?

        /** Whether it can change the episode now; behind another screen it loads nothing. */
        val loadsVideos: Boolean

        /** What follows the episode the player shows, or null at the end. */
        val nextEpisodeId: Long?

        /** The receiver played the episode to its end; [advance] when the player should play the next. */
        fun onReceiverFinished(advance: Boolean)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val episodeSender by lazy { EpisodeCastSender(context, opensControls = false) }
    private var started = false
    private var attachedPlayer: AttachedPlayer? = null

    /** Sends the next episode; until it's done, the end of the current one starts nothing more. */
    private var advanceJob: Job? = null

    /** Starts following cast sessions; later calls do nothing. */
    @Synchronized
    fun start() {
        if (started) return
        started = true
        merge(directController.episodeEnded, CastProgressSync.googleEpisodeEnded)
            .onEach(::onEpisodeEnded)
            .launchIn(scope)
    }

    fun attach(player: AttachedPlayer) {
        attachedPlayer = player
    }

    fun detach(player: AttachedPlayer) {
        if (attachedPlayer === player) attachedPlayer = null
    }

    private fun onEpisodeEnded(episodeId: Long) {
        if (advanceJob?.isActive == true) return
        advanceJob = scope.launch {
            // Before anything moves on: the player saves the episode it leaves as it knows it.
            CastProgressSync.finish(context, episodeId)
            val autoplay = playerPreferences.autoplayEnabled().get()
            val player = attachedPlayer?.takeIf { it.castingEpisodeId == episodeId }
            if (player == null) {
                if (autoplay) playNext(episodeId) { nextInPlaylist(episodeId) }
                return@launch
            }
            val nextId = player.nextEpisodeId.takeIf { autoplay }
            val playerAdvances = nextId != null && player.loadsVideos
            player.onReceiverFinished(advance = playerAdvances)
            if (nextId != null && !playerAdvances) playNext(episodeId) { nextId }
        }
    }

    private suspend fun nextInPlaylist(episodeId: Long): Long? {
        val anime = getEpisode.await(episodeId)?.let { getAnime.await(it.animeId) } ?: return null
        return PlayerPlaylist.next(playlist.episodes(anime, episodeId), episodeId)?.id
    }

    /** Sends the episode [findNextId] gives to the receiver that finished [episodeId]. */
    private suspend fun playNext(episodeId: Long, findNextId: suspend () -> Long?) {
        // What the user started, stopped or connected meanwhile wins.
        val stillEnded = { CastProgressSync.isStillEnded(context, episodeId) }
        val sent = try {
            val (anime, next) = withIOContext {
                val next = findNextId()?.let { getEpisode.await(it) } ?: return@withIOContext null
                getAnime.await(next.animeId)?.let { it to next }
            } ?: return
            // In a watch party the host may be the only one who chooses, as in the player.
            if (!watchPartyManager.mayOpen(anime.id, next.id)) return
            if (!stillEnded()) return
            logcat(LogPriority.INFO) { "Cast: episode $episodeId ended, sending ${next.name}" }
            episodeSender.send(
                anime = anime,
                episode = next,
                mode = CastSendMode.PLAY_NOW,
                quiet = true,
                stillWanted = stillEnded,
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            logcat(LogPriority.ERROR, e) { "Cast: could not send the episode after $episodeId" }
            false
        }
        if (!sent && stillEnded()) context.toast(TLMR.strings.cast_next_episode_failed)
    }
}
