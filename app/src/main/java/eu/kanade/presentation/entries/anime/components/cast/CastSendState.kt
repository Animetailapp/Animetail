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
import eu.kanade.tachiyomi.ui.player.cast.EpisodeCastSender
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import tachiyomi.core.common.i18n.stringResource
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
     * Sends [episodes] in order. [ask] shows the choice even when the user saved one, as when
     * they asked to cast from an episode's menu.
     */
    fun send(
        anime: Anime,
        episodes: List<Episode>,
        video: Video? = null,
        ask: Boolean = false,
        onDispatched: () -> Unit = {},
    ) {
        if (episodes.isEmpty()) return
        val request = PendingCast(anime, episodes, video, onDispatched)
        val savedMode = preferences.castSendMode().get()
        if (episodes.size > 1) {
            // Several episodes only make sense one after another: the first plays, the rest follow it.
            dispatch(request, CastSendMode.PLAY_NOW)
        } else if (ask || savedMode == CastSendMode.ASK) {
            pending = request
        } else {
            dispatch(request, savedMode)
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
        // Direct Cast has no queue: each load replaces what plays, so only the first episode is sent.
        val directCast = EpisodeCastSender.usesDirectCast(context)
        if (directCast && request.episodes.size > 1) context.toast(TLMR.strings.cast_queue_unsupported)
        val episodes = if (directCast) request.episodes.take(1) else request.episodes
        val several = episodes.size > 1
        request.onDispatched()
        context.toast(
            if (several) {
                context.stringResource(TLMR.strings.cast_sending_episodes, episodes.size)
            } else {
                context.stringResource(TLMR.strings.cast_loading_video)
            },
        )
        ProcessLifecycleOwner.get().lifecycleScope.launch {
            val sent = episodes.withIndex().count { (index, episode) ->
                sender.send(
                    anime = request.anime,
                    episode = episode,
                    mode = if (index == 0) mode else CastSendMode.ADD_TO_QUEUE,
                    video = request.video.takeIf { index == 0 },
                    quiet = several,
                )
            }
            if (several) context.toast(context.stringResource(TLMR.strings.cast_episodes_sent, sent, episodes.size))
        }
    }
}

data class PendingCast(
    val anime: Anime,
    val episodes: List<Episode>,
    val video: Video?,
    val onDispatched: () -> Unit,
)

@Composable
fun rememberCastSendState(): CastSendState {
    val context = LocalContext.current
    return remember(context) { CastSendState(context) }
}
