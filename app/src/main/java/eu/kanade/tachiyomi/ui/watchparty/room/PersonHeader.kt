package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.ui.watchparty.components.PartyTag
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** Who they are and what they are doing, with a glow of the color of it. */
@Composable
internal fun PersonHeader(person: Person, state: WatchPartyState.InRoom, modifier: Modifier = Modifier) {
    val participant = person.participant
    val color = person.state.textColor()
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        Box(
            modifier = Modifier
                .size(GLOW_SIZE)
                .background(Brush.radialGradient(listOf(color.copy(alpha = .35f), Color.Transparent)), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            PersonAvatar(
                name = participant.name,
                state = person.state,
                surface = MaterialTheme.colorScheme.surfaceContainerHigh,
                size = 80.dp,
            )
        }
        Text(
            text = participant.name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
        Surface(shape = CircleShape, color = color.copy(alpha = .14f), contentColor = color) {
            Text(
                text = person.stateText(),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (participant.id == state.room.hostId) PartyTag(stringResource(TLMR.strings.watch_party_host))
            if (participant.id == state.selfId) PartyTag(stringResource(TLMR.strings.watch_party_you))
            if (state.isFriend(participant)) PartyTag(stringResource(TLMR.strings.watch_party_friend))
            if (participant.isMuted) PartyTag(stringResource(TLMR.strings.watch_party_muted))
        }
        if (participant.id in state.friendRequests.asked) {
            StepText(stringResource(TLMR.strings.watch_party_friend_asked))
        }
    }
}

private val GLOW_SIZE = 112.dp
