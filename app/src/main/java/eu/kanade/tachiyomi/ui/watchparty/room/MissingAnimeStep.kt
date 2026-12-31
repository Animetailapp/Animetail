package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.episode.PartyAnime
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisode
import eu.kanade.tachiyomi.ui.watchparty.picker.AnimePickerSheet
import eu.kanade.tachiyomi.ui.watchparty.picker.AnimeRow
import eu.kanade.tachiyomi.ui.watchparty.picker.PickerSource
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/**
 * For whoever doesn't have what the room watches: what looks like it here, and where else to look.
 *
 * @param title the one of the series, which is the one to look for.
 * @param details the season and the episode.
 */
@Composable
internal fun MissingAnimeStep(
    episode: PartyEpisode.NotFound,
    hostName: String,
    sourceName: String,
    title: String,
    details: List<String>,
    manager: WatchPartyManager,
) {
    val openFullSearch = rememberFullSearch(manager)
    var isSearching by rememberSaveable { mutableStateOf(false) }
    if (!episode.hasSource && sourceName.isNotEmpty()) {
        StepText(stringResource(TLMR.strings.watch_party_missing_source, hostName, sourceName))
    }
    Suggestions(episode.suggestions, onChoose = manager::chooseAnime)
    Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
        FilledTonalButton(onClick = { isSearching = true }, modifier = Modifier.weight(1f)) {
            Icon(Icons.Outlined.Search, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
            Text(
                stringResource(TLMR.strings.watch_party_search_sources),
                Modifier.padding(start = ButtonDefaults.IconSpacing),
            )
        }
        TextButton(onClick = manager::searchAgain) { Text(stringResource(MR.strings.action_retry)) }
    }
    if (isSearching) {
        AnimePickerSheet(
            title = stringResource(TLMR.strings.watch_party_choose_same),
            onDismiss = { isSearching = false },
            onPick = {
                isSearching = false
                manager.chooseAnime(it.animeId)
            },
            startsAt = PickerSource.Search,
            query = title,
            onOpenFullSearch = {
                isSearching = false
                openFullSearch(it)
            },
            subtitle = (listOf(title) + details).joinToString(" · "),
        )
    }
}

@Composable
private fun Suggestions(suggestions: List<PartyAnime>?, onChoose: (animeId: Long) -> Unit) {
    when {
        suggestions == null -> SearchingRow(stringResource(TLMR.strings.watch_party_suggesting))

        suggestions.isEmpty() -> StepText(stringResource(TLMR.strings.watch_party_no_suggestions))

        else -> Column {
            Text(stringResource(TLMR.strings.watch_party_is_it), style = MaterialTheme.typography.titleSmall)
            StepText(stringResource(TLMR.strings.watch_party_is_it_help))
            suggestions.forEach { anime -> AnimeRow(anime, onClick = { onChoose(anime.animeId) }) }
        }
    }
}

@Composable
internal fun SearchingRow(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
    ) {
        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        StepText(text)
    }
}
