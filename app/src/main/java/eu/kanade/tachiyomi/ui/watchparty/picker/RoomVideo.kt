package eu.kanade.tachiyomi.ui.watchparty.picker

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.episode.PartyAnime
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisode
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisodeFinder
import eu.kanade.tachiyomi.data.watchparty.episode.PartyLibrary
import eu.kanade.tachiyomi.data.watchparty.room.PlannedAnime
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.core.navigation.GlobalAnimeSearchRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** Puts in the room of this device what its host chooses. */
internal class RoomVideo(
    private val context: Context,
    private val scope: CoroutineScope,
    private val manager: WatchPartyManager,
    private val library: PartyLibrary,
    private val finder: PartyEpisodeFinder,
) {
    private var search: Job? = null

    /** Puts [anime], which this device may have to look for. Its episode is chosen afterwards. */
    fun put(anime: PlannedAnime) {
        search?.cancel()
        val before = watched()
        search = scope.launch {
            val found = finder.findPlanned(anime, chosenAnimeId = null)
            // Sources may take long, and the host has put something else meanwhile.
            if (watched() != before) return@launch
            when (found) {
                is PartyEpisode.Planned -> manager.plan(anime, found)
                else -> context.toast(TLMR.strings.watch_party_cannot_tell)
            }
        }
    }

    private fun watched() = (manager.state.value as? WatchPartyState.InRoom)?.room?.let {
        Triple(it.id, it.planned, it.content?.copy(durationMillis = null))
    }

    /** @param beforehand prepares the room and tells whether to go on. */
    fun put(choice: VideoChoice, beforehand: () -> Boolean = { true }) {
        search?.cancel()
        scope.launch {
            when (choice) {
                is VideoChoice.OfEpisode -> if (beforehand()) {
                    manager.shareAgain()
                    MainActivity.startPlayerActivity(context, choice.animeId, choice.episodeId, extPlayer = false)
                }

                is VideoChoice.OnlyTitle -> {
                    // Creating the room takes the lobby out of the screen, so nothing can wait after it.
                    val plan = library.plan(choice.animeId)
                    if (plan == null) context.toast(TLMR.strings.watch_party_cannot_tell)
                    if (beforehand() && plan != null) manager.plan(plan.first, plan.second)
                }
            }
        }
    }
}

@Composable
internal fun rememberRoomVideo(manager: WatchPartyManager): RoomVideo {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember(manager) {
        val graph = context.appGraph
        RoomVideo(context, scope, manager, graph.partyLibrary, graph.partyEpisodeFinder)
    }
}

/** The whole way from choosing an anime to choosing its episode. */
@Composable
internal fun VideoPicker(startsAt: PickerSource, onDismiss: () -> Unit, onChoose: (VideoChoice) -> Unit) {
    val navigator = LocalNavigator.current
    var anime by remember { mutableStateOf<PartyAnime?>(null) }
    when (val chosen = anime) {
        null -> AnimePickerSheet(
            title = stringResource(TLMR.strings.watch_party_pick),
            onDismiss = onDismiss,
            onPick = { anime = it },
            startsAt = startsAt,
            onOpenFullSearch = {
                onDismiss()
                navigator.push(GlobalAnimeSearchRoute(it))
            },
        )

        else -> EpisodeChoiceSheet(chosen, onDismiss = { anime = null }, onChoose = onChoose)
    }
}
