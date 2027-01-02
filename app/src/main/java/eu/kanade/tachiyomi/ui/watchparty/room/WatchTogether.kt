package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisode
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import eu.kanade.tachiyomi.ui.watchparty.components.FactTile
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** For a guest who has the episode: where it comes from, the button to go with the room, and the other ways. */
@Composable
internal fun WatchTogether(
    state: WatchPartyState.InRoom,
    content: WatchedContent,
    episode: PartyEpisode.Found,
    manager: WatchPartyManager,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall)) {
        Sources(state, content, episode, manager)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
        ) {
            PlayButton(stringResource(TLMR.strings.watch_party_watch_together), episode)
            StepText(stringResource(TLMR.strings.watch_party_starts_with_others))
            Options { tile ->
                DownloadOption(episode, tile)
                if (state.canGetVideo) HostVideoOption(state, manager, tile)
                CastOption(episode, tile)
            }
        }
    }
}

/** Side by side, as the same title in another source may be another video. */
@Composable
private fun Sources(
    state: WatchPartyState.InRoom,
    content: WatchedContent,
    episode: PartyEpisode.Found,
    manager: WatchPartyManager,
) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        val tile = Modifier.weight(1f).fillMaxHeight()
        // Syncplay has no room for it.
        if (content.sourceName.isNotEmpty()) {
            FactTile(
                icon = Icons.Outlined.Extension,
                label = stringResource(TLMR.strings.watch_party_host_source),
                value = content.sourceName,
                modifier = tile,
            )
        }
        WrongVideo(state, manager, rememberFullSearch(manager)) { onClick ->
            FactTile(
                icon = Icons.Outlined.PhoneAndroid,
                label = stringResource(TLMR.strings.watch_party_own_source),
                value = listOfNotNull(episode.sourceName, episode.ownName).joinToString("\n"),
                modifier = tile,
                action = stringResource(TLMR.strings.watch_party_change_match),
                onClick = onClick,
            )
        }
    }
}

/**
 * Two in each line, and the last one alone takes it whole. They bring the space above them, as there may be none.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Options(content: @Composable FlowRowScope.(tile: Modifier) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        maxItemsInEachRow = 2,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) { content(Modifier.weight(1f).fillMaxRowHeight().padding(top = MaterialTheme.padding.small)) }
}
