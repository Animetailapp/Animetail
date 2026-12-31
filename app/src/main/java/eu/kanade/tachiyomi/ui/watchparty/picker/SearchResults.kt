package eu.kanade.tachiyomi.ui.watchparty.picker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.data.watchparty.episode.PartyAnime
import eu.kanade.tachiyomi.data.watchparty.episode.SourceResults
import eu.kanade.tachiyomi.ui.watchparty.room.StepText
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** What each source finds, as soon as it answers. */
@Composable
internal fun SearchResults(
    state: AnimePickerState,
    onPick: (PartyAnime) -> Unit,
    onOpenFullSearch: ((query: String) -> Unit)?,
    modifier: Modifier,
) {
    val fullSearch: (@Composable () -> Unit)? = onOpenFullSearch?.let { open ->
        { FullSearchButton(onClick = { open(state.query.trim()) }) }
    }
    val search = state.search
        ?: return NoResults(stringResource(TLMR.strings.watch_party_search_hint), modifier, fullSearch)
    if (search.results.isEmpty()) {
        val text = stringResource(TLMR.strings.watch_party_search_empty)
        return NoResults(text.takeIf { search.pending == 0 }, modifier, fullSearch)
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
        if (search.pending > 0) {
            StepText(stringResource(TLMR.strings.watch_party_sources_pending, search.pending))
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        if (search.results.size > 1) SourceChips(search.results, state.shownSourceId, state::showOnly)
        val shown = search.results.find { it.sourceId == state.shownSourceId }
        if (shown != null) {
            AnimeGrid(shown.animes, { it }, state.query, Modifier.weight(1f)) { anime ->
                AnimeCard(anime, details = null, onClick = { onPick(anime) })
            }
        } else {
            val list = rememberLazyListState()
            StartsAtTop(state.query, search.results, list) { list.requestScrollToItem(0) }
            LazyColumn(
                state = list,
                // As wide as the sheet, or it would only scroll over the covers when they are few.
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
            ) {
                items(search.results, key = SourceResults::sourceId) { SourceRow(it, onPick) }
            }
        }
        fullSearch?.invoke()
    }
}

@Composable
private fun SourceChips(results: List<SourceResults>, shownSourceId: Long?, onShow: (Long?) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
        item {
            FilterChip(
                selected = shownSourceId == null,
                onClick = { onShow(null) },
                label = { Text(stringResource(TLMR.strings.watch_party_all_sources)) },
            )
        }
        items(results, key = SourceResults::sourceId) { source ->
            FilterChip(
                selected = source.sourceId == shownSourceId,
                onClick = { onShow(source.sourceId) },
                label = { Text("${source.sourceName} · ${source.animes.size}") },
            )
        }
    }
}

@Composable
private fun SourceRow(source: SourceResults, onPick: (PartyAnime) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
        Text(source.sourceName, style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall)) {
            items(source.animes, key = PartyAnime::animeId) { anime ->
                AnimeCard(anime, details = null, onClick = { onPick(anime) }, Modifier.width(CARD_WIDTH))
            }
        }
    }
}

@Composable
private fun FullSearchButton(onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Outlined.TravelExplore, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
        Text(
            stringResource(TLMR.strings.watch_party_change_explore),
            Modifier.padding(start = ButtonDefaults.IconSpacing),
        )
    }
}
