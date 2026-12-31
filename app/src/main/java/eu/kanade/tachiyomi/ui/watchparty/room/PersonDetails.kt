package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.room.Participant
import eu.kanade.tachiyomi.data.watchparty.room.PlannedAnime
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import eu.kanade.tachiyomi.data.watchparty.room.fullTitle
import eu.kanade.tachiyomi.ui.watchparty.components.FactTile
import eu.kanade.tachiyomi.ui.watchparty.components.FoundCover
import eu.kanade.tachiyomi.ui.watchparty.components.asPlayerTime
import eu.kanade.tachiyomi.ui.watchparty.components.episodeText
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** What they watch and where they are in it, and how it gets to them. */
@Composable
internal fun PersonDetails(participant: Participant, state: WatchPartyState.InRoom, positionMillis: Long?) {
    val content = participant.watchedContent(state.room)
    val source = participant.sourceText()
    val way = participant.wayText(state)
    if (content == null && source == null && way == null) return
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
        if (content != null) WatchedCard(content, positionMillis)
        if (source != null || way != null) {
            Row(
                modifier = Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                val tile = Modifier.weight(1f).fillMaxHeight()
                source?.let {
                    FactTile(Icons.Outlined.Extension, stringResource(TLMR.strings.watch_party_person_source), it, tile)
                }
                way?.let {
                    FactTile(Icons.Outlined.Dns, stringResource(TLMR.strings.watch_party_person_connection), it, tile)
                }
            }
        }
    }
}

@Composable
private fun WatchedCard(content: WatchedContent, positionMillis: Long?) {
    val anime = PlannedAnime(content.title, content.sourceName, content.sourceId, content.seriesTitle)
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(MaterialTheme.padding.mediumSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
        ) {
            FoundCover(anime, width = 60.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall)) {
                Text(
                    text = content.fullTitle(),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = content.episodeText(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (positionMillis != null) Progress(positionMillis, content.durationMillis?.takeIf { it > 0 })
            }
        }
    }
}

@Composable
private fun Progress(positionMillis: Long, durationMillis: Long?) {
    if (durationMillis != null) {
        LinearProgressIndicator(
            progress = { positionMillis.toFloat() / durationMillis },
            modifier = Modifier.fillMaxWidth().padding(top = MaterialTheme.padding.extraSmall),
        )
    }
    Text(
        text = listOfNotNull(positionMillis, durationMillis).joinToString(" / ") { it.asPlayerTime() },
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
