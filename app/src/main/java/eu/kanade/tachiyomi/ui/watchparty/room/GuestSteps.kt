package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.runtime.Composable
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisode
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import eu.kanade.tachiyomi.ui.watchparty.components.episodeText
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun PlannedGuestStep(state: WatchPartyState.InRoom, manager: WatchPartyManager) {
    val planned = state.room.planned ?: return
    when (val episode = state.episode) {
        is PartyEpisode.NotFound -> MissingAnimeStep(
            episode = episode,
            hostName = state.hostName,
            sourceName = planned.sourceName,
            title = planned.seriesTitle ?: planned.title,
            details = listOfNotNull(planned.title.takeIf { it != planned.seriesTitle && planned.seriesTitle != null }),
            manager = manager,
        )

        is PartyEpisode.Planned -> {
            StepText(stringResource(TLMR.strings.watch_party_planned_ready, state.hostName, episode.sourceName))
            WrongVideo(state, manager, rememberFullSearch(manager))
        }

        else -> SearchingRow(stringResource(TLMR.strings.watch_party_searching_anime))
    }
}

@Composable
internal fun GuestStep(state: WatchPartyState.InRoom, content: WatchedContent, manager: WatchPartyManager) {
    when (val episode = state.episode) {
        is PartyEpisode.None, is PartyEpisode.Searching, is PartyEpisode.Planned ->
            SearchingRow(stringResource(TLMR.strings.watch_party_searching_episode))

        is PartyEpisode.Found if state.isCasting && state.following.isWatching ->
            StepText(stringResource(TLMR.strings.watch_party_on_tv))

        is PartyEpisode.Found -> {
            WatchTogether(state, content, episode, manager)
        }

        is PartyEpisode.MissingEpisode -> {
            StepText(stringResource(TLMR.strings.watch_party_missing_episode, episode.sourceName))
            WrongVideo(state, manager, rememberFullSearch(manager))
            if (state.canGetVideo) HostVideoStep(state, manager)
            MissingAnimeStep(
                content,
                PartyEpisode.NotFound(hasSource = true, suggestions = emptyList()),
                state,
                manager,
            )
        }

        is PartyEpisode.NotFound -> {
            if (state.canGetVideo) HostVideoStep(state, manager)
            MissingAnimeStep(content, episode, state, manager)
        }
    }
}

@Composable
private fun MissingAnimeStep(
    content: WatchedContent,
    episode: PartyEpisode.NotFound,
    state: WatchPartyState.InRoom,
    manager: WatchPartyManager,
) = MissingAnimeStep(
    episode = episode,
    hostName = state.hostName,
    sourceName = content.sourceName,
    title = content.seriesTitle ?: content.title,
    details = listOfNotNull(
        content.title.takeIf { content.seriesTitle != null && it != content.seriesTitle },
        content.episodeText(),
    ),
    manager = manager,
)
