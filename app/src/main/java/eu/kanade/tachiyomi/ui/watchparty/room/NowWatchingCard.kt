package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisode
import eu.kanade.tachiyomi.ui.main.MainActivity
import kotlinx.coroutines.launch
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** What the room watches, always with the button for the next step. */
@Composable
internal fun NowWatchingCard(state: WatchPartyState.InRoom, manager: WatchPartyManager, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Box {
            state.episode.cover()?.let { Backdrop(it) }
            Column(
                modifier = Modifier.animateContentSize().padding(MaterialTheme.padding.medium),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
            ) {
                val content = state.room.content
                when {
                    state.isReconnecting -> Waiting(stringResource(TLMR.strings.watch_party_reconnecting))

                    content != null -> {
                        WatchedEpisode(state, content)
                        RoomProgress(state, content)
                        if (state.isHost) HostStep(state, manager) else GuestStep(state, content, manager)
                    }

                    state.room.planned != null -> {
                        PlannedVideo(state, state.room.planned)
                        if (state.isHost) PlannedHostStep(state, manager) else PlannedGuestStep(state, manager)
                    }

                    state.isHost -> EpisodePicker(state, manager)

                    else -> Waiting(stringResource(TLMR.strings.watch_party_waiting_host, state.hostName))
                }
            }
            SourcePill(state)
        }
    }
}

@Composable
internal fun PlayButton(text: String, episode: PartyEpisode.Found, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Button(
        // Other players can't be kept in sync, so it's always the one of the app.
        onClick = {
            scope.launch {
                MainActivity.startPlayerActivity(context, episode.animeId, episode.episodeId, extPlayer = false)
            }
        },
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(horizontal = MaterialTheme.padding.mediumSmall),
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null)
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = MaterialTheme.padding.small),
        )
    }
}

@Composable
private fun Waiting(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
    ) {
        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
        Text(text, style = MaterialTheme.typography.titleSmall)
    }
}
