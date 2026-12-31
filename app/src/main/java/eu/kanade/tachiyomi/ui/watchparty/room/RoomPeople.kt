package eu.kanade.tachiyomi.ui.watchparty.room

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.connection.syncplay.SyncplayRoom
import eu.kanade.tachiyomi.data.watchparty.room.Participant
import eu.kanade.tachiyomi.data.watchparty.sync.countApart
import eu.kanade.tachiyomi.data.watchparty.sync.peopleInOrder
import eu.kanade.tachiyomi.ui.watchparty.components.CardShape
import eu.kanade.tachiyomi.ui.watchparty.components.asPlayerTime
import kotlinx.coroutines.delay
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Who is in the room and how each one goes.
 *
 * @param isOnItsOwn whether nothing else is shown with it, so there is place for everyone and what they watch.
 */
@Composable
internal fun RoomPeople(
    state: WatchPartyState.InRoom,
    manager: WatchPartyManager,
    modifier: Modifier = Modifier,
    isOnItsOwn: Boolean = false,
) {
    var showsEveryone by rememberSaveable { mutableStateOf(isOnItsOwn) }
    var isInviting by rememberSaveable { mutableStateOf(false) }
    var openedId by rememberSaveable { mutableStateOf<String?>(null) }
    var expelled by remember { mutableStateOf<Participant?>(null) }
    val hostMillis by rememberHostMillis(state.hostClockOffsetMillis)
    val people = state.room.peopleInOrder(state.selfId).map { state.room.person(it, hostMillis) }
    val shown = if (showsEveryone) people else people.take(MAX_SHOWN)
    val surface = MaterialTheme.colorScheme.surfaceContainer

    Column(modifier, verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium)) {
        Surface(Modifier.fillMaxWidth(), shape = CardShape, color = surface) {
            Column(Modifier.padding(vertical = MaterialTheme.padding.small)) {
                PeopleSummary(people, state, showsContent = isOnItsOwn)
                shown.forEach { person ->
                    PersonRow(
                        person = person,
                        room = state,
                        position = person.participant.positionIn(state.room, hostMillis)?.asPlayerTime(),
                        surface = surface,
                        onClick = { openedId = person.participant.id },
                    )
                }
                if (shown.size < people.size) {
                    TextButton(
                        onClick = { showsEveryone = true },
                        modifier = Modifier.padding(horizontal = MaterialTheme.padding.small),
                    ) { Text(stringResource(TLMR.strings.watch_party_show_everyone)) }
                }
                if (state.invitation != null) InviteRow(onClick = { isInviting = true })
            }
        }
        if (state.refusedPeople.isNotEmpty()) {
            RefusedPeople(state.refusedPeople, onLetIn = { deviceId -> manager.asHost { letBackIn(deviceId) } })
        }
    }

    people.find { it.participant.id == openedId }?.let { opened ->
        PersonSheet(
            person = opened,
            state = state,
            positionMillis = opened.participant.positionIn(state.room, hostMillis),
            manager = manager,
            onExpel = {
                openedId = null
                expelled = opened.participant
            },
            onDismiss = { openedId = null },
        )
    }
    expelled?.let { participant ->
        ExpelDialog(
            name = participant.name,
            onDismiss = { expelled = null },
            onExpel = { isBlocked ->
                expelled = null
                manager.asHost { if (isBlocked) block(participant.id) else expel(participant.id) }
            },
        )
    }
    if (isInviting) InviteSheet(state, manager, onDismiss = { isInviting = false })
}

/** The clock of the host, moving while it's shown. Null until it's known. */
@Composable
internal fun rememberHostMillis(offsetMillis: Long?): State<Long?> =
    produceState(offsetMillis?.plus(SystemClock.elapsedRealtime()), offsetMillis) {
        while (offsetMillis != null) {
            value = SystemClock.elapsedRealtime() + offsetMillis
            delay(CLOCK_INTERVAL_MILLIS)
        }
    }

/** How many they are, what they watch and whether they go together. */
@Composable
private fun PeopleSummary(people: List<Person>, state: WatchPartyState.InRoom, showsContent: Boolean) {
    val isAlone = people.size == 1
    val apart = countApart(people.filter { it.participant.id != state.room.hostId }.map(Person::state))
    Column(
        modifier = Modifier.padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.small),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
    ) {
        Text(
            text = if (isAlone) {
                stringResource(TLMR.strings.watch_party_alone)
            } else {
                pluralStringResource(TLMR.plurals.watch_party_people, people.size, people.size)
            },
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        if (isAlone && state.invitation != null) StepText(stringResource(TLMR.strings.watch_party_alone_help))
        state.room.content?.takeIf { showsContent }?.let {
            Text(
                text = it.episodeAndTitle(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (apart != null) TogetherLine(apart)
    }
}

@Composable
private fun TogetherLine(apart: Int) {
    val color = if (apart == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = if (apart == 0) Icons.Outlined.CheckCircle else Icons.Outlined.Schedule,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = if (apart == 0) {
                stringResource(TLMR.strings.watch_party_everyone_together)
            } else {
                pluralStringResource(TLMR.plurals.watch_party_people_apart, apart, apart)
            },
            style = MaterialTheme.typography.labelLarge,
            color = color,
        )
    }
}

@Composable
private fun InviteRow(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 68.dp)
            .padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
    ) {
        Box(
            modifier = Modifier.size(PERSON_AVATAR_SIZE).background(colors.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.PersonAdd, contentDescription = null, tint = colors.onPrimaryContainer)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(TLMR.strings.watch_party_invite),
                style = MaterialTheme.typography.titleMedium,
                color = colors.primary,
            )
            StepText(stringResource(TLMR.strings.watch_party_invite_ways))
        }
    }
}

/** Participants only reach the host, and Syncplay has no friends. */
internal fun WatchPartyState.InRoom.canAskFriend(participant: Participant): Boolean {
    val isReachable = participant.id != selfId && (isHost || participant.id == room.hostId)
    return isReachable && participant.isConnected && !SyncplayRoom.isFromSyncplay(participant.id) &&
        !isFriend(participant) && participant.id !in friendRequests.asked
}

/** Another participant, who this user doesn't reach. */
internal fun WatchPartyState.InRoom.isTooFarToAsk(participant: Participant): Boolean =
    !isHost && participant.id != room.hostId && !SyncplayRoom.isFromSyncplay(participant.id)

private const val MAX_SHOWN = 5
private const val CLOCK_INTERVAL_MILLIS = 500L
