package eu.kanade.tachiyomi.ui.watchparty.picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.tachiyomi.data.watchparty.episode.PartyAnime
import eu.kanade.tachiyomi.ui.watchparty.components.partyText
import eu.kanade.tachiyomi.ui.watchparty.room.StepText
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun RecentResults(state: AnimePickerState, onPick: (PartyAnime) -> Unit, modifier: Modifier) {
    val recent = state.recent
    if (recent.isNullOrEmpty()) {
        val isFiltered = state.query.isNotBlank()
        val text = if (isFiltered) TLMR.strings.watch_party_search_empty else TLMR.strings.watch_party_history_empty
        return NoResults(stringResource(text).takeIf { recent != null }, modifier)
    }
    AnimeGrid(recent, { it }, state.query, modifier) { anime ->
        AnimeCard(anime, details = anime.nextEpisode?.partyText(), onClick = { onPick(anime) })
    }
}

@Composable
internal fun <T> AnimeGrid(
    entries: List<T>,
    animeOf: (T) -> PartyAnime,
    query: String,
    modifier: Modifier = Modifier,
    card: @Composable (T) -> Unit,
) {
    val grid = rememberLazyGridState()
    StartsAtTop(query, entries, grid) { grid.requestScrollToItem(0) }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(CARD_WIDTH),
        state = grid,
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
    ) {
        items(entries, key = { animeOf(it).animeId }) { card(it) }
    }
}

/**
 * @param details what tells the most about it here, like its next episode.
 * @param badge over the cover, like how many episodes are left.
 */
@Composable
internal fun AnimeCard(
    anime: PartyAnime,
    details: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: String? = null,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
    ) {
        Box {
            ItemCover.Book(anime.cover, Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium)
            if (badge != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.TopEnd).padding(MaterialTheme.padding.extraSmall),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
        // Away from the rounded corners, which would cut the last line.
        Column(Modifier.padding(horizontal = 6.dp).padding(bottom = MaterialTheme.padding.small)) {
            Text(
                text = anime.title,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (details != null) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** @param text null while it's still loading. */
@Composable
internal fun NoResults(text: String?, modifier: Modifier, action: (@Composable () -> Unit)? = null) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium, Alignment.CenterVertically),
    ) {
        if (text == null) CircularProgressIndicator() else StepText(text)
        action?.invoke()
    }
}

internal val CARD_WIDTH = 92.dp
