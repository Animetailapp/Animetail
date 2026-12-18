package eu.kanade.presentation.entries.anime.components.cast

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.ui.player.cast.CastSendMode
import eu.kanade.tachiyomi.ui.player.cast.DownloadedCastEpisode
import eu.kanade.tachiyomi.ui.player.cast.EpisodeCastSender
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import logcat.LogPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.i18n.tail.TLMR

/**
 * Sends episodes to the cast device, first asking whether to play them now or queue them unless
 * the user chose to always do one of them.
 */
@Stable
class CastSendState internal constructor(private val context: Context) {
    private val preferences = context.appGraph.playerPreferences

    /** The episodes waiting for the user to pick play now or queue. */
    var pending by mutableStateOf<PendingCast?>(null)
        private set

    /**
     * Sends [episodes] of [anime] in order. [ask] shows the choice even when the user saved one, as
     * when they asked to cast from an episode's menu.
     */
    fun send(
        anime: Anime,
        episodes: List<Episode>,
        video: Video? = null,
        ask: Boolean = false,
        onDispatched: () -> Unit = {},
    ) = send(episodes.map { CastEpisode(anime, it) }, video, ask, onDispatched = onDispatched)

    /**
     * Sends [episodes], which may belong to different anime, in order. [toQueue] skips the choice
     * and queues them even when it's a single episode.
     */
    fun send(
        episodes: List<CastEpisode>,
        video: Video? = null,
        ask: Boolean = false,
        toQueue: Boolean = false,
        onDispatched: () -> Unit = {},
    ) {
        if (episodes.isEmpty()) return
        val request = PendingCast(episodes, video, onDispatched)
        val savedMode = preferences.castSendMode().get()
        if (toQueue || episodes.size > 1) {
            // Several episodes go to the queue in order; the first starts only when nothing is loaded.
            dispatch(request, CastSendMode.ADD_TO_QUEUE)
        } else if (ask || savedMode == CastSendMode.ASK) {
            pending = request
        } else {
            dispatch(request, savedMode)
        }
    }

    var isQueueingDownloads by mutableStateOf(false)
        private set

    internal fun enqueueDownloads(
        downloads: List<DownloadedCastEpisode>,
        requestedCount: Int,
        onQueued: () -> Unit,
    ) {
        if (downloads.isEmpty() || isQueueingDownloads) return
        isQueueingDownloads = true
        context.toast(context.stringResource(TLMR.strings.cast_sending_episodes, downloads.size))
        ProcessLifecycleOwner.get().lifecycleScope.launch {
            try {
                val sent = EpisodeCastSender(context).enqueueDownloads(downloads)
                if (sent > 0) onQueued()
                context.toast(context.stringResource(TLMR.strings.cast_episodes_sent, sent, requestedCount))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                logcat(LogPriority.ERROR, error)
                context.toast(TLMR.strings.cast_error_loading)
            } finally {
                isQueueingDownloads = false
            }
        }
    }

    fun confirm(mode: CastSendMode, rememberChoice: Boolean) {
        val request = pending ?: return
        pending = null
        if (rememberChoice) preferences.castSendMode().set(mode)
        dispatch(request, mode)
    }

    fun dismiss() {
        pending = null
    }

    // The first episode goes as chosen, the others after it in the queue. Resolving videos takes a
    // while, so it outlives the screen or sheet it was asked from.
    private fun dispatch(request: PendingCast, mode: CastSendMode) {
        val sender = EpisodeCastSender(context)
        val episodes = request.episodes
        val several = episodes.size > 1
        request.onDispatched()
        context.toast(
            if (several) {
                context.stringResource(TLMR.strings.cast_sending_episodes, episodes.size)
            } else {
                context.stringResource(TLMR.strings.cast_loading_video)
            },
        )
        val scope = ProcessLifecycleOwner.get().lifecycleScope
        val batch = scope.launch {
            var sent = 0
            for ((index, item) in episodes.withIndex()) {
                val accepted = sender.send(
                    anime = item.anime,
                    episode = item.episode,
                    mode = if (index == 0) mode else CastSendMode.ADD_TO_QUEUE,
                    video = request.video.takeIf { index == 0 },
                    quiet = several,
                )
                if (accepted) sent++
            }
            if (several) context.toast(context.stringResource(TLMR.strings.cast_episodes_sent, sent, episodes.size))
        }
        // Disconnecting drops what's left of the batch instead of resolving and failing each episode.
        val disconnectWatch = scope.launch {
            sender.awaitDisconnect()
            batch.cancel()
        }
        batch.invokeOnCompletion { disconnectWatch.cancel() }
    }
}

/** An episode to cast with the anime it belongs to. */
data class CastEpisode(val anime: Anime, val episode: Episode)

data class PendingCast(
    val episodes: List<CastEpisode>,
    val video: Video?,
    val onDispatched: () -> Unit,
)

@Composable
fun rememberCastSendState(): CastSendState {
    val context = LocalContext.current
    return remember(context) { CastSendState(context) }
}
