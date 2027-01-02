package eu.kanade.tachiyomi.ui.watchparty.picker

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.episode.AnimeContents
import eu.kanade.tachiyomi.data.watchparty.episode.PartyAnime
import eu.kanade.tachiyomi.ui.watchparty.components.PartySheet
import eu.kanade.tachiyomi.ui.watchparty.components.SectionTitle
import eu.kanade.tachiyomi.ui.watchparty.components.partyText
import eu.kanade.tachiyomi.ui.watchparty.room.StepText
import mihon.app.di.appGraph
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** What the user chose for the room. */
internal sealed interface VideoChoice {
    val animeId: Long

    data class OfEpisode(override val animeId: Long, val episodeId: Long) : VideoChoice

    /** The others know what comes next, and the episode is chosen later. */
    data class OnlyTitle(override val animeId: Long) : VideoChoice
}

/**
 * Chooses the episode of [anime] to go on with, any other, or none yet.
 *
 * @param allowsOnlyTitle false when the title is already chosen.
 * @param suggestsNext false when it isn't about going on where this user was.
 */
@Composable
internal fun EpisodeChoiceSheet(
    anime: PartyAnime,
    onDismiss: () -> Unit,
    onChoose: (VideoChoice) -> Unit,
    allowsOnlyTitle: Boolean = true,
    suggestsNext: Boolean = true,
) {
    val library = LocalContext.current.appGraph.partyLibrary
    // A season is another anime inside of its series.
    var shown by remember { mutableStateOf(anime) }
    val contents by produceState<ContentsState>(ContentsState.Loading, shown.animeId) {
        value = ContentsState.Loading
        value = ContentsState.Loaded(library.contentsOf(shown.animeId))
    }
    PartySheet(shown.title, onDismiss, subtitle = shown.sourceName, isScrollable = false) {
        BackHandler(enabled = shown != anime) { shown = anime }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = LIST_HEIGHT)) {
            item {
                QuickChoices(
                    next = (contents.episodes()?.next ?: shown.nextEpisode).takeIf { suggestsNext },
                    onEpisode = { onChoose(VideoChoice.OfEpisode(shown.animeId, it.id)) },
                    onOnlyTitle = { onChoose(VideoChoice.OnlyTitle(shown.animeId)) }.takeIf { allowsOnlyTitle },
                )
            }
            when (val loaded = (contents as? ContentsState.Loaded)?.contents) {
                is AnimeContents.Seasons -> {
                    item { ListTitle(stringResource(TLMR.strings.watch_party_choose_season)) }
                    items(loaded.seasons, key = PartyAnime::animeId) { AnimeRow(it, onClick = { shown = it }) }
                }

                is AnimeContents.Episodes if loaded.episodes.isNotEmpty() -> {
                    item { ListTitle(stringResource(TLMR.strings.watch_party_choose_episode)) }
                    items(loaded.episodes, key = Episode::id) { episode ->
                        EpisodeRow(episode) { onChoose(VideoChoice.OfEpisode(shown.animeId, episode.id)) }
                    }
                }

                else -> item {
                    if (contents is ContentsState.Loading) {
                        Box(Modifier.fillMaxWidth().padding(MaterialTheme.padding.large), Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        StepText(stringResource(TLMR.strings.watch_party_no_episodes))
                    }
                }
            }
        }
    }
}

private sealed interface ContentsState {
    data object Loading : ContentsState
    data class Loaded(val contents: AnimeContents?) : ContentsState
}

private fun ContentsState.episodes() = (this as? ContentsState.Loaded)?.contents as? AnimeContents.Episodes

@Composable
private fun QuickChoices(next: Episode?, onEpisode: (Episode) -> Unit, onOnlyTitle: (() -> Unit)?) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall)) {
        if (next != null) {
            Button(onClick = { onEpisode(next) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Text(
                    text = stringResource(TLMR.strings.watch_party_play_episode, next.partyText()),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = MaterialTheme.padding.small),
                )
            }
        }
        if (onOnlyTitle != null) {
            FilledTonalButton(onClick = onOnlyTitle, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(TLMR.strings.watch_party_only_title))
            }
            StepText(stringResource(TLMR.strings.watch_party_only_title_summary))
        }
    }
}

@Composable
private fun ListTitle(text: String) {
    SectionTitle(text, Modifier.padding(top = MaterialTheme.padding.medium, bottom = MaterialTheme.padding.small))
}

@Composable
private fun EpisodeRow(episode: Episode, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .alpha(if (episode.seen) SEEN_ALPHA else 1f)
            .padding(vertical = MaterialTheme.padding.mediumSmall, horizontal = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = episode.partyText(),
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (episode.seen) {
            Icon(
                Icons.Outlined.Check,
                stringResource(TLMR.strings.watch_party_seen),
                Modifier.size(18.dp),
            )
        }
    }
}

private val LIST_HEIGHT = 480.dp
private const val SEEN_ALPHA = .55f
