package eu.kanade.tachiyomi.ui.watchparty.poll

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.room.Participant
import eu.kanade.tachiyomi.data.watchparty.room.ParticipantMessage
import eu.kanade.tachiyomi.data.watchparty.room.Poll
import eu.kanade.tachiyomi.data.watchparty.room.PollOption
import eu.kanade.tachiyomi.data.watchparty.room.fullTitle
import eu.kanade.tachiyomi.data.watchparty.room.tieBreaker
import eu.kanade.tachiyomi.data.watchparty.room.voters
import eu.kanade.tachiyomi.ui.watchparty.components.AvatarStack
import eu.kanade.tachiyomi.ui.watchparty.components.CardShape
import eu.kanade.tachiyomi.ui.watchparty.components.FoundCover
import eu.kanade.tachiyomi.ui.watchparty.components.IconBadge
import eu.kanade.tachiyomi.ui.watchparty.components.PartyCard
import eu.kanade.tachiyomi.ui.watchparty.components.text
import eu.kanade.tachiyomi.ui.watchparty.picker.rememberRoomVideo
import eu.kanade.tachiyomi.ui.watchparty.room.rememberHostMillis
import kotlinx.coroutines.flow.mapNotNull
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.math.roundToInt

/** The poll of the room, with what the host can do with it. */
@Composable
internal fun RoomPoll(poll: Poll, state: WatchPartyState.InRoom, manager: WatchPartyManager) {
    PollCard(
        poll = poll,
        ownVote = poll.votes[state.selfId].orEmpty(),
        people = state.room.participants,
        hostMillis = rememberHostMillis(state.hostClockOffsetMillis).value,
        voterCount = state.room.voters().size,
        canVote = state.isHost || state.room.settings.participantsCanVote,
        onVote = { manager.send(ParticipantMessage.Vote(poll.id, it)) },
        outcome = { if (state.isHost && poll.isClosed) PollOutcome(poll, manager) },
    ) {
        if (!state.isHost) {
            if (!poll.isClosed && poll.authorId == state.selfId) {
                TextButton(onClick = { manager.send(ParticipantMessage.ClosePoll(poll.id)) }) {
                    Text(stringResource(TLMR.strings.watch_party_close_poll))
                }
            }
            return@PollCard
        }
        if (poll.isClosed) {
            TextButton(onClick = { manager.asHost { removePoll() } }) {
                Text(stringResource(TLMR.strings.watch_party_poll_remove))
            }
        } else {
            TextButton(onClick = { manager.asHost { closePoll() } }) {
                Text(stringResource(TLMR.strings.watch_party_close_poll))
            }
        }
    }
}

@Composable
private fun PollCard(
    poll: Poll,
    ownVote: Set<Int>,
    people: List<Participant>,
    hostMillis: Long?,
    voterCount: Int,
    canVote: Boolean,
    onVote: (Set<Int>) -> Unit,
    outcome: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    val isOpen = canVote && !poll.isClosed && (poll.allowsChanges || ownVote.isEmpty())
    // With several options, or without a way back, the vote is only sent when the user says it's ready.
    val needsConfirmation = poll.allowsSeveral || !poll.allowsChanges
    var chosen by remember(poll.id, ownVote) { mutableStateOf(ownVote) }
    var isExpanded by rememberSaveable(poll.id) { mutableStateOf(true) }
    fun choose(option: Int) {
        chosen = when {
            poll.allowsSeveral -> if (option in chosen) chosen - option else chosen + option
            option in chosen && poll.allowsChanges -> emptySet()
            else -> setOf(option)
        }
        if (!needsConfirmation) onVote(chosen)
    }
    if (!isExpanded) {
        return FoldedPoll(poll, poll.outline(hostMillis, voterCount), onUnfold = { isExpanded = true })
    }
    PartyCard(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        PollHeader(poll, poll.rules(hostMillis), onFold = { isExpanded = false })
        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
            poll.options.forEachIndexed { index, option ->
                PollOptionRow(
                    option = option,
                    voters = poll.votersOf(index).mapNotNull { id -> people.find { it.id == id } },
                    votes = poll.votersOf(index).size,
                    totalVoters = poll.votes.size,
                    isChosen = index in chosen,
                    isWinner = poll.isClosed && index in poll.winners,
                    allowsSeveral = poll.allowsSeveral,
                    onClick = { choose(index) }.takeIf { isOpen },
                )
            }
        }
        if (isOpen && needsConfirmation && chosen != ownVote) {
            Button(onClick = { onVote(chosen) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(TLMR.strings.watch_party_poll_vote))
            }
        }
        outcome()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = votesText(poll, voterCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            actions()
        }
    }
}

/** What the host can do with what was chosen. */
@Composable
private fun PollOutcome(poll: Poll, manager: WatchPartyManager) {
    val video = rememberRoomVideo(manager)
    val tieBreaker = poll.tieBreaker(TIE_BREAKER_MILLIS)
    val anime = poll.winners.singleOrNull()?.let(poll.options::get)?.anime
    when {
        tieBreaker != null -> FilledTonalButton(
            onClick = { manager.asHost { startPoll(tieBreaker) } },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(TLMR.strings.watch_party_poll_tie_break)) }

        anime != null -> Button(onClick = { video.put(anime) }, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(TLMR.strings.watch_party_poll_put_winner, anime.fullTitle()),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** While it's open, how many are left to vote is what matters. */
@Composable
internal fun votesText(poll: Poll, voterCount: Int): String {
    val votes = poll.votes.size
    return if (poll.isClosed || votes > voterCount) {
        pluralStringResource(TLMR.plurals.watch_party_votes, votes, votes)
    } else {
        stringResource(TLMR.strings.watch_party_poll_voted, votes, voterCount)
    }
}

@Composable
private fun PollHeader(poll: Poll, rules: List<String>, onFold: () -> Unit) {
    val expansion = stringResource(TLMR.strings.watch_party_help_expanded)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onFold)
            .semantics { stateDescription = expansion },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
    ) {
        IconBadge(Icons.Outlined.Poll)
        Column(Modifier.weight(1f)) {
            Text(poll.question, style = MaterialTheme.typography.titleMedium)
            Text(
                text = rules.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(Icons.Outlined.ExpandLess, contentDescription = null)
    }
}

/** For those who want to keep the poll without it taking the screen. */
@Composable
private fun FoldedPoll(poll: Poll, outline: List<String>, onUnfold: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val expansion = stringResource(TLMR.strings.watch_party_help_collapsed)
    Surface(
        onClick = onUnfold,
        modifier = Modifier.fillMaxWidth().semantics { stateDescription = expansion },
        shape = CardShape,
        color = colors.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
        ) {
            IconBadge(Icons.Outlined.Poll)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = poll.question,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = outline.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.Outlined.ExpandMore, contentDescription = null)
        }
    }
}

/** What is worth knowing without opening it: what won, or how it goes. */
@Composable
private fun Poll.outline(hostMillis: Long?, voterCount: Int): List<String> = if (isClosed) {
    listOf(stringResource(TLMR.strings.watch_party_poll_closed)) + winners.map { options[it].text }
} else {
    listOfNotNull(votesText(this, voterCount), timeLeft(hostMillis))
}

@Composable
private fun Poll.rules(hostMillis: Long?): List<String> {
    if (isClosed) return listOf(stringResource(TLMR.strings.watch_party_poll_closed))
    return listOfNotNull(
        stringResource(
            if (allowsSeveral) TLMR.strings.watch_party_poll_several else TLMR.strings.watch_party_poll_single,
        ),
        stringResource(TLMR.strings.watch_party_poll_final).takeIf { !allowsChanges },
        timeLeft(hostMillis),
    )
}

/** Fills up with its share of the votes, and shows who chose it. */
@Composable
private fun PollOptionRow(
    option: PollOption,
    voters: List<Participant>,
    votes: Int,
    totalVoters: Int,
    isChosen: Boolean,
    isWinner: Boolean,
    allowsSeveral: Boolean,
    onClick: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    val share by animateFloatAsState(if (totalVoters == 0) 0f else votes.toFloat() / totalVoters, label = "votes")
    val fill = if (isChosen || isWinner) colors.primaryContainer else colors.surfaceContainerHighest
    val role = if (allowsSeveral) Role.Checkbox else Role.RadioButton
    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(if (isChosen) 2.dp else 1.dp, if (isChosen) colors.primary else colors.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .selectable(isChosen, enabled = onClick != null, role = role, onClick = { onClick?.invoke() }),
    ) {
        Row(
            modifier = Modifier
                .drawBehind { drawRect(fill, size = size.copy(width = size.width * share)) }
                .padding(MaterialTheme.padding.mediumSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
        ) {
            option.anime?.let { FoundCover(it) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
                Text(
                    text = option.text,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold.takeIf { isChosen || isWinner },
                    maxLines = MAX_OPTION_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
                // Next to a cover there is room below the title, and the title needs the width.
                if (option.anime != null) OptionVotes(share, voters)
            }
            if (option.anime == null) OptionVotes(share, voters)
            Icon(
                imageVector = choiceIcon(isChosen, isWinner, allowsSeveral),
                contentDescription = null,
                tint = if (isChosen || isWinner) colors.primary else colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OptionVotes(share: Float, voters: List<Participant>) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        Text("${(share * 100).roundToInt()} %", style = MaterialTheme.typography.labelLarge)
        AvatarStack(voters, size = 22.dp)
    }
}

private fun choiceIcon(isChosen: Boolean, isWinner: Boolean, allowsSeveral: Boolean): ImageVector = when {
    isWinner -> Icons.Outlined.EmojiEvents
    allowsSeveral -> if (isChosen) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank
    else -> if (isChosen) Icons.Outlined.RadioButtonChecked else Icons.Outlined.RadioButtonUnchecked
}

private const val MAX_OPTION_LINES = 2
private const val TIE_BREAKER_MILLIS = 60_000L
