package eu.kanade.tachiyomi.ui.watchparty

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarTitle
import eu.kanade.tachiyomi.data.watchparty.EndReason
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.ui.watchparty.alpha.AlphaSheet
import eu.kanade.tachiyomi.ui.watchparty.alpha.AlphaTitle
import eu.kanade.tachiyomi.ui.watchparty.components.ParticipantAvatar
import eu.kanade.tachiyomi.ui.watchparty.components.PasswordField
import eu.kanade.tachiyomi.ui.watchparty.components.message
import eu.kanade.tachiyomi.ui.watchparty.lobby.JoinRoomSheet
import eu.kanade.tachiyomi.ui.watchparty.lobby.LobbySettingsAction
import eu.kanade.tachiyomi.ui.watchparty.lobby.WatchPartyLobby
import eu.kanade.tachiyomi.ui.watchparty.room.OpenAcceptedVideo
import eu.kanade.tachiyomi.ui.watchparty.room.PartyRoom
import eu.kanade.tachiyomi.ui.watchparty.room.PartyRoomActions
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.WatchPartySettingsRoute
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun WatchPartyScreen() {
    val navigator = LocalNavigator.current
    val manager = LocalContext.current.appGraph.watchPartyManager
    val state by manager.state.collectAsState()
    val inRoom = state as? WatchPartyState.InRoom
    val openedInvitation by manager.openedInvitation.collectAsState()

    var showsAlphaInfo by rememberSaveable { mutableStateOf(false) }

    // The rooms are part of this screen, so going back from one that didn't open returns to them.
    val returnsToRooms = state is WatchPartyState.Joining || state is WatchPartyState.Ended
    fun goBack() {
        when (state) {
            is WatchPartyState.Joining -> manager.leave()
            is WatchPartyState.Ended -> manager.dismissEnd()
            else -> navigator.pop()
        }
    }
    BackHandler(enabled = returnsToRooms, onBack = ::goBack)

    Scaffold(
        topBar = { behavior ->
            AppBar(
                titleContent = {
                    if (inRoom == null) {
                        AlphaTitle(onOpenInfo = { showsAlphaInfo = true })
                    } else {
                        val people = inRoom.room.participants.size
                        AppBarTitle(
                            title = inRoom.room.name,
                            subtitle = pluralStringResource(TLMR.plurals.watch_party_people, people, people),
                        )
                    }
                },
                navigateUp = ::goBack,
                actions = {
                    if (inRoom != null) {
                        PartyRoomActions(inRoom, manager)
                    } else {
                        LobbySettingsAction(onClick = { navigator.push(WatchPartySettingsRoute) })
                    }
                },
                scrollBehavior = behavior,
            )
        },
    ) { contentPadding ->
        val modifier = Modifier.fillMaxSize().imePadding()
        when (val current = state) {
            is WatchPartyState.None -> WatchPartyLobby(
                manager = manager,
                onInvitation = manager::openInvitation,
                onOpenAlphaInfo = { showsAlphaInfo = true },
                contentPadding = contentPadding.plus(MaterialTheme.padding.medium),
                modifier = modifier,
            )

            is WatchPartyState.Joining ->
                JoiningContent(current, manager::leave, modifier.padding(contentPadding))

            is WatchPartyState.InRoom -> {
                OpenAcceptedVideo(manager)
                PartyRoom(current, manager, modifier.padding(contentPadding))
            }

            is WatchPartyState.Ended -> {
                val retried = current.invitation
                if (retried != null) {
                    WrongPasswordContent(
                        roomName = retried.name,
                        onRetry = { password -> manager.join(retried, password) },
                        onDismiss = manager::dismissEnd,
                        modifier = modifier.padding(contentPadding),
                    )
                } else {
                    EndedContent(
                        reason = current.reason,
                        onJoinAgain = manager::joinAgain,
                        onDismiss = manager::dismissEnd,
                        modifier = modifier.padding(contentPadding),
                    )
                }
            }
        }
    }

    if (showsAlphaInfo) AlphaSheet(onDismiss = { showsAlphaInfo = false })

    val invitation = openedInvitation ?: return
    JoinRoomSheet(
        invitation = invitation,
        userName = manager.userName(),
        closesOwnRoom = inRoom?.isHost == true,
        onDismiss = { manager.openInvitation(null) },
        onJoin = { password -> manager.join(invitation, password) },
    )
}

@Composable
private fun PaddingValues.plus(all: Dp): PaddingValues {
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(direction) + all,
        top = calculateTopPadding() + all,
        end = calculateEndPadding(direction) + all,
        bottom = calculateBottomPadding() + all,
    )
}

@Composable
private fun JoiningContent(state: WatchPartyState.Joining, onCancel: () -> Unit, modifier: Modifier) {
    CenteredColumn(modifier) {
        ParticipantAvatar(state.roomName, size = 88.dp)
        Text(state.roomName, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
        val text = if (state.isWaitingForApproval) {
            TLMR.strings.watch_party_waiting_approval
        } else {
            TLMR.strings.watch_party_joining
        }
        Text(
            text = stringResource(text),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        OutlinedButton(onClick = onCancel) { Text(stringResource(MR.strings.action_cancel)) }
    }
}

@Composable
private fun EndedContent(
    reason: EndReason,
    onJoinAgain: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier,
) {
    val message = reason.message()
    CenteredColumn(modifier) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
            Icon(message.icon, contentDescription = null, Modifier.padding(MaterialTheme.padding.medium).size(32.dp))
        }
        Text(
            text = stringResource(message.title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(message.text),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (reason in RECOVERABLE) {
            Button(onClick = onJoinAgain) { Text(stringResource(TLMR.strings.watch_party_join_again)) }
            TextButton(onClick = onDismiss) { Text(stringResource(TLMR.strings.watch_party_back_to_rooms)) }
        } else {
            Button(onClick = onDismiss) { Text(stringResource(TLMR.strings.watch_party_back_to_rooms)) }
        }
    }
}

/** The room may still be open, so there is no need to look for it. */
private val RECOVERABLE = setOf(EndReason.LostConnection, EndReason.NoConnection, EndReason.OnlyNearby)

@Composable
private fun WrongPasswordContent(
    roomName: String,
    onRetry: (password: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier,
) {
    var password by remember { mutableStateOf("") }
    fun retry() {
        if (password.isNotEmpty()) onRetry(password)
    }
    CenteredColumn(modifier.verticalScroll(rememberScrollState())) {
        ParticipantAvatar(roomName, size = 72.dp)
        Text(roomName, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        PasswordField(
            value = password,
            label = stringResource(TLMR.strings.watch_party_password),
            onChange = { password = it },
            // Until another one is written.
            error = stringResource(TLMR.strings.watch_party_wrong_password).takeIf { password.isEmpty() },
            onDone = ::retry,
            modifier = Modifier.widthIn(max = 420.dp),
        )
        Button(onClick = ::retry, enabled = password.isNotEmpty()) {
            Text(stringResource(TLMR.strings.watch_party_enter_room))
        }
        TextButton(onClick = onDismiss) { Text(stringResource(TLMR.strings.watch_party_back_to_rooms)) }
    }
}

@Composable
private fun CenteredColumn(modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier.padding(MaterialTheme.padding.large),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        content()
    }
}
