package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.episode.PartyAnime
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisode
import eu.kanade.tachiyomi.data.watchparty.room.fullTitle
import eu.kanade.tachiyomi.ui.watchparty.components.ActionRow
import eu.kanade.tachiyomi.ui.watchparty.components.PartySheet
import eu.kanade.tachiyomi.ui.watchparty.components.episodeText
import eu.kanade.tachiyomi.ui.watchparty.picker.AnimePickerSheet
import eu.kanade.tachiyomi.ui.watchparty.picker.EpisodeChoiceSheet
import eu.kanade.tachiyomi.ui.watchparty.picker.PickerSource
import eu.kanade.tachiyomi.ui.watchparty.picker.VideoChoice
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

private enum class Correction { Menu, Title, Episode }

/**
 * For a guest whose device opens something that isn't what the host watches, found alone or chosen by mistake.
 *
 * @param onOpenFullSearch null in the player, which has no way to the rest of the app.
 */
@Composable
internal fun WrongVideo(
    state: WatchPartyState.InRoom,
    manager: WatchPartyManager,
    onOpenFullSearch: ((query: String) -> Unit)? = null,
    trigger: @Composable (onClick: () -> Unit) -> Unit = { WrongVideoButton(it) },
) {
    val own = state.episode.asAnime(state) ?: return
    val content = state.room.content
    var step by rememberSaveable { mutableStateOf<Correction?>(null) }
    val close = { step = null }
    trigger { step = Correction.Menu }
    when (step) {
        null -> Unit

        Correction.Menu -> PartySheet(
            title = stringResource(TLMR.strings.watch_party_wrong_video),
            subtitle = stringResource(TLMR.strings.watch_party_wrong_video_help, state.hostName, state.watchedText()),
            onDismissRequest = close,
        ) {
            Column {
                ActionRow(
                    icon = Icons.Outlined.Search,
                    title = stringResource(TLMR.strings.watch_party_choose_other_title),
                    summary = stringResource(TLMR.strings.watch_party_choose_other_title_summary, own.sourceName),
                    onClick = { step = Correction.Title },
                )
                if (content != null) {
                    ActionRow(
                        icon = Icons.Outlined.FormatListNumbered,
                        title = stringResource(TLMR.strings.watch_party_choose_other_episode),
                        summary = stringResource(TLMR.strings.watch_party_choose_other_episode_summary),
                        onClick = { step = Correction.Episode },
                    )
                }
            }
        }

        Correction.Title -> AnimePickerSheet(
            title = stringResource(TLMR.strings.watch_party_choose_same),
            onDismiss = close,
            onPick = {
                close()
                manager.chooseAnime(it.animeId)
            },
            startsAt = PickerSource.Search,
            query = content?.let { it.seriesTitle ?: it.title }
                ?: state.room.planned?.let { it.seriesTitle ?: it.title }.orEmpty(),
            subtitle = state.watchedText(),
            onOpenFullSearch = onOpenFullSearch?.let { open ->
                { query ->
                    close()
                    open(query)
                }
            },
        )

        Correction.Episode -> EpisodeChoiceSheet(
            anime = own,
            onDismiss = close,
            onChoose = { choice ->
                close()
                if (choice is VideoChoice.OfEpisode) manager.chooseEpisode(choice.animeId, choice.episodeId)
            },
            allowsOnlyTitle = false,
            suggestsNext = false,
        )
    }
}

@Composable
private fun WrongVideoButton(onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Outlined.SwapHoriz, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
        Text(
            text = stringResource(TLMR.strings.watch_party_wrong_video),
            modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
        )
    }
}

/** What this device has for the room, null when there is nothing to correct. */
private fun PartyEpisode.asAnime(state: WatchPartyState.InRoom): PartyAnime? {
    val title = state.room.content?.title ?: state.room.planned?.title ?: return null
    return when (this) {
        is PartyEpisode.Found -> PartyAnime(animeId, title, sourceName, cover)
        is PartyEpisode.MissingEpisode -> PartyAnime(animeId, title, sourceName, cover)
        is PartyEpisode.Planned -> PartyAnime(animeId, title, sourceName, cover)
        is PartyEpisode.None, is PartyEpisode.Searching, is PartyEpisode.NotFound -> null
    }
}

@Composable
private fun WatchPartyState.InRoom.watchedText(): String =
    room.content?.let { "${it.fullTitle()} · ${it.episodeText()}" } ?: room.planned?.fullTitle().orEmpty()
