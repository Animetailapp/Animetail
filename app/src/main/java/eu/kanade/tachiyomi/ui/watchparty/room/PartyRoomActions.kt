package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.room.NewPoll
import eu.kanade.tachiyomi.ui.watchparty.poll.NewPollSheet
import kotlinx.collections.immutable.toImmutableList
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

internal enum class RoomSheet { None, Settings, NewPoll, Close }

/** The poll, the settings and the way out, for any bar at the top of the room. */
@Composable
internal fun PartyRoomActions(state: WatchPartyState.InRoom, manager: WatchPartyManager) {
    var sheet by rememberSaveable { mutableStateOf(RoomSheet.None) }
    RoomActionButtons(state, manager, onOpen = { sheet = it })
    RoomSheets(sheet, state, manager, onDismiss = { sheet = RoomSheet.None })
}

@Composable
internal fun RoomActionButtons(
    state: WatchPartyState.InRoom,
    manager: WatchPartyManager,
    onOpen: (RoomSheet) -> Unit,
) {
    val newPoll = AppBar.Action(
        title = stringResource(TLMR.strings.watch_party_new_poll),
        icon = Icons.Outlined.Poll,
        onClick = { onOpen(RoomSheet.NewPoll) },
    )
    val settings = AppBar.Action(
        title = stringResource(TLMR.strings.watch_party_settings),
        icon = Icons.Outlined.Settings,
        onClick = { onOpen(RoomSheet.Settings) },
    )
    val leave = AppBar.Action(
        title = stringResource(
            if (state.isHost) TLMR.strings.watch_party_close_room else TLMR.strings.watch_party_leave,
        ),
        icon = Icons.AutoMirrored.Outlined.Logout,
        onClick = { if (state.isHost && state.others.isNotEmpty()) onOpen(RoomSheet.Close) else manager.leave() },
    )
    AppBarActions(listOfNotNull(newPoll.takeIf { state.canStartPoll }, settings, leave).toImmutableList())
}

/** What [RoomActionButtons] opens. Apart from them, for those bars that hide while the user writes in one of these. */
@Composable
internal fun RoomSheets(
    sheet: RoomSheet,
    state: WatchPartyState.InRoom,
    manager: WatchPartyManager,
    onDismiss: () -> Unit,
) {
    when (sheet) {
        RoomSheet.None -> Unit

        RoomSheet.Settings -> RoomSettingsSheet(state, manager, onDismiss = onDismiss)

        RoomSheet.NewPoll -> NewPollSheet(
            onDismiss = onDismiss,
            onCreate = { poll ->
                onDismiss()
                manager.startPoll(poll)
            },
        )

        RoomSheet.Close -> CloseRoomDialog(onDismiss = onDismiss, onConfirm = manager::leave)
    }
}
