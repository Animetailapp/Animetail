package eu.kanade.tachiyomi.ui.watchparty.poll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.room.Poll
import eu.kanade.tachiyomi.data.watchparty.room.voters
import eu.kanade.tachiyomi.ui.watchparty.components.asPlayerTime
import eu.kanade.tachiyomi.ui.watchparty.room.rememberHostMillis
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** An open poll over the chat, in a color of its own until this user votes. */
@Composable
internal fun PollBanner(poll: Poll, state: WatchPartyState.InRoom, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val voters = state.room.voters()
    val isToVote = state.selfId !in poll.votes && voters.any { it.id == state.selfId }
    Surface(
        onClick = onOpen,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (isToVote) colors.primaryContainer else colors.surfaceContainerHigh,
        contentColor = if (isToVote) colors.onPrimaryContainer else colors.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = MaterialTheme.padding.mediumSmall, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
        ) {
            Icon(Icons.Outlined.Poll, contentDescription = null)
            Column(Modifier.weight(1f)) {
                Text(
                    text = poll.question,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        votesText(poll, voters.size),
                        poll.timeLeft(rememberHostMillis(state.hostClockOffsetMillis).value),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isToVote) {
                Button(onClick = onOpen) { Text(stringResource(TLMR.strings.watch_party_poll_vote_now)) }
            } else {
                OutlinedButton(onClick = onOpen) { Text(stringResource(TLMR.strings.watch_party_poll_open)) }
            }
        }
    }
}

/** Null when nothing but the host ends it. */
@Composable
internal fun Poll.timeLeft(hostMillis: Long?): String? {
    val end = endsAtHostMillis ?: return null
    if (hostMillis == null) return null
    return stringResource(TLMR.strings.watch_party_poll_left, (end - hostMillis).coerceAtLeast(0).asPlayerTime())
}
