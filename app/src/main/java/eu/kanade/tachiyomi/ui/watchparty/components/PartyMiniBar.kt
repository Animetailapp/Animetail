package eu.kanade.tachiyomi.ui.watchparty.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisode
import eu.kanade.tachiyomi.data.watchparty.room.fullTitle
import kotlinx.coroutines.flow.firstOrNull
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** The way back to the room from the rest of the app. */
@Composable
internal fun PartyMiniBar(manager: WatchPartyManager, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val state by manager.state.collectAsState()
    val inRoom = state as? WatchPartyState.InRoom
    AnimatedVisibility(inRoom != null, modifier, enter = expandVertically(), exit = shrinkVertically()) {
        if (inRoom == null) return@AnimatedVisibility
        Column {
            inRoom.requests.firstOrNull()?.let {
                RequestCard(it, manager, Modifier.fillMaxWidth().padding(MaterialTheme.padding.small))
            }
            Surface(onClick = onClick, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(
                        horizontal = MaterialTheme.padding.medium,
                        vertical = MaterialTheme.padding.small,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                ) {
                    AvatarStack(inRoom.room.participants)
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = inRoom.room.name,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = inRoom.summary(),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = stringResource(TLMR.strings.watch_party_enter_room),
                    )
                }
            }
        }
    }
}

@Composable
private fun WatchPartyState.InRoom.summary(): String {
    val content = room.content
    return when {
        isReconnecting -> stringResource(TLMR.strings.watch_party_reconnecting)
        content == null && room.planned != null -> room.planned.fullTitle()
        content == null && isHost -> stringResource(TLMR.strings.watch_party_bar_pick)
        content == null -> stringResource(TLMR.strings.watch_party_waiting_host, hostName)
        !isHost && episode is PartyEpisode.Found -> stringResource(TLMR.strings.watch_party_bar_watch, content.title)
        else -> "${content.fullTitle()} · ${content.episodeText()}"
    }
}
