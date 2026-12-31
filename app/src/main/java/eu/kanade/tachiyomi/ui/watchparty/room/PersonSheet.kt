package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.ui.watchparty.components.TwoPartSheet
import eu.kanade.tachiyomi.ui.watchparty.components.UserNameSheet

/**
 * All that is known of someone of the room, and what can be done with them.
 *
 * @param positionMillis where they are in the video, null when it isn't known.
 */
@Composable
internal fun PersonSheet(
    person: Person,
    state: WatchPartyState.InRoom,
    positionMillis: Long?,
    manager: WatchPartyManager,
    onExpel: () -> Unit,
    onDismiss: () -> Unit,
) {
    var isRenaming by rememberSaveable { mutableStateOf(false) }
    if (isRenaming) {
        UserNameSheet(
            name = person.participant.name,
            onDismiss = onDismiss,
            onSave = {
                onDismiss()
                manager.changeUserName(it)
            },
        )
        return
    }
    TwoPartSheet(
        onDismissRequest = onDismiss,
        first = { PersonHeader(person, state) },
        second = {
            PersonDetails(person.participant, state, positionMillis)
            PersonActions(
                participant = person.participant,
                state = state,
                onRename = { isRenaming = true },
                onAskFriend = {
                    onDismiss()
                    manager.askToBeFriends(person.participant.id)
                },
                onRemoveFriend = {
                    onDismiss()
                    manager.removeFriend(person.participant.id)
                },
                onMute = { manager.asHost { mute(person.participant.id, !person.participant.isMuted) } },
                onExpel = onExpel,
            )
        },
    )
}
