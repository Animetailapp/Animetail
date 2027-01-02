package eu.kanade.tachiyomi.ui.watchparty.player

import android.content.res.Configuration
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.player.components.PlayerSheet
import eu.kanade.tachiyomi.data.watchparty.Following
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.connection.RoomInvitation
import eu.kanade.tachiyomi.data.watchparty.open.NearbyRoom
import eu.kanade.tachiyomi.data.watchparty.open.RoomSearch
import eu.kanade.tachiyomi.data.watchparty.open.toLobbyRoom
import eu.kanade.tachiyomi.data.watchparty.room.fullTitle
import eu.kanade.tachiyomi.data.watchparty.sharing.HostVideo
import eu.kanade.tachiyomi.ui.watchparty.components.CardShape
import eu.kanade.tachiyomi.ui.watchparty.components.PartyCard
import eu.kanade.tachiyomi.ui.watchparty.components.PartyTag
import eu.kanade.tachiyomi.ui.watchparty.components.RequestCard
import eu.kanade.tachiyomi.ui.watchparty.components.episodeText
import eu.kanade.tachiyomi.ui.watchparty.lobby.InvitationSheet
import eu.kanade.tachiyomi.ui.watchparty.lobby.JoinRoomSheet
import eu.kanade.tachiyomi.ui.watchparty.lobby.RoomCard
import eu.kanade.tachiyomi.ui.watchparty.lobby.RoomsHeader
import eu.kanade.tachiyomi.ui.watchparty.poll.PollBanner
import eu.kanade.tachiyomi.ui.watchparty.poll.RoomPoll
import eu.kanade.tachiyomi.ui.watchparty.room.ChatInput
import eu.kanade.tachiyomi.ui.watchparty.room.ChatList
import eu.kanade.tachiyomi.ui.watchparty.room.InviteCard
import eu.kanade.tachiyomi.ui.watchparty.room.PaceControls
import eu.kanade.tachiyomi.ui.watchparty.room.RoomActionButtons
import eu.kanade.tachiyomi.ui.watchparty.room.RoomPeople
import eu.kanade.tachiyomi.ui.watchparty.room.RoomSheet
import eu.kanade.tachiyomi.ui.watchparty.room.RoomSheets
import eu.kanade.tachiyomi.ui.watchparty.room.StepText
import eu.kanade.tachiyomi.ui.watchparty.room.WrongVideo
import eu.kanade.tachiyomi.ui.watchparty.room.key
import eu.kanade.tachiyomi.ui.watchparty.settings.reach
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** The room while watching: beside the video in landscape, so it isn't covered, and below it in portrait. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlayerPartyPanel(manager: WatchPartyManager, onDismissRequest: () -> Unit) {
    val state by manager.state.collectAsState()
    KeepPlayerStill()
    if (LocalConfiguration.current.orientation != Configuration.ORIENTATION_LANDSCAPE) {
        PlayerSheet(onDismissRequest) { PanelContent(state, manager, Modifier.fillMaxHeight(SHEET_HEIGHT)) }
        return
    }

    val visibility = remember { MutableTransitionState(false).apply { targetState = true } }
    LaunchedEffect(visibility.currentState, visibility.isIdle) {
        if (visibility.isIdle && !visibility.currentState) onDismissRequest()
    }
    val keyboard = LocalSoftwareKeyboardController.current
    val isWriting = WindowInsets.isImeVisible
    // Whoever is writing wants to see the messages again, not to close them.
    val dismiss: () -> Unit = { if (isWriting) keyboard?.hide() else visibility.targetState = false }
    BackHandler(onBack = dismiss)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = dismiss),
        contentAlignment = Alignment.CenterEnd,
    ) {
        AnimatedVisibility(visibility, enter = slideInHorizontally { it }, exit = slideOutHorizontally { it }) {
            Surface(
                // Without its own click, touching the panel would close it.
                onClick = {},
                interactionSource = null,
                shape = CardShape,
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(PANEL_WIDTH).fillMaxHeight().padding(MaterialTheme.padding.small),
            ) { PanelContent(state, manager, Modifier.fillMaxSize()) }
        }
    }
}

/** The player would move as a whole for the keyboard, on top of the space the panel already leaves for it. */
@Composable
private fun KeepPlayerStill() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val previousMode = window.attributes.softInputMode
        window.setSoftInputMode(
            // Older versions only tell the size of the keyboard to the windows that resize for it.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            } else {
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
            },
        )
        onDispose { window.setSoftInputMode(previousMode) }
    }
}

@Composable
private fun PanelContent(state: WatchPartyState, manager: WatchPartyManager, modifier: Modifier) {
    if (state is WatchPartyState.InRoom) {
        RoomInPlayer(state, manager, modifier.imePadding())
    } else {
        StartInPlayer(state, manager, modifier)
    }
}

private enum class PanelTab(val text: StringResource) {
    Chat(TLMR.strings.watch_party_tab_chat),
    People(TLMR.strings.watch_party_tab_people),
    Room(TLMR.strings.watch_party_tab_room),
}

/** Only the messages stay while writing, as the keyboard leaves little room for them in landscape. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomInPlayer(state: WatchPartyState.InRoom, manager: WatchPartyManager, modifier: Modifier) {
    var tab by rememberSaveable { mutableStateOf(PanelTab.Chat) }
    var sheet by rememberSaveable { mutableStateOf(RoomSheet.None) }
    val focus = LocalFocusManager.current
    // The keyboard of a sheet isn't for the messages.
    val isWriting = WindowInsets.isImeVisible && sheet == RoomSheet.None
    RoomSheets(sheet, state, manager, onDismiss = { sheet = RoomSheet.None })
    Column(modifier.navigationBarsPadding()) {
        AnimatedVisibility(!isWriting) {
            Column {
                PanelHeader(state, manager, onOpen = { sheet = it })
                PanelTabs(tab, state, onSelect = { tab = it })
            }
        }
        state.requests.firstOrNull()?.takeIf { !isWriting }?.let {
            RequestCard(it, manager, Modifier.fillMaxWidth().padding(MaterialTheme.padding.small))
        }
        when (tab) {
            PanelTab.Chat -> {
                state.room.poll?.takeIf { !it.isClosed && !isWriting }?.let {
                    PollBanner(
                        poll = it,
                        state = state,
                        onOpen = { tab = PanelTab.Room },
                        modifier = Modifier.padding(MaterialTheme.padding.small),
                    )
                }
                ChatList(
                    state = state,
                    modifier = Modifier.weight(1f).pointerInput(Unit) { detectTapGestures { focus.clearFocus() } },
                    startsAtTheEnd = true,
                )
                ChatInput(state, manager, isCompact = isWriting)
            }

            PanelTab.People -> PanelList(Modifier.weight(1f)) {
                item { RoomPeople(state, manager, isOnItsOwn = true) }
            }

            PanelTab.Room -> PanelList(Modifier.weight(1f)) {
                val poll = state.room.poll
                // While it's open it's what brings people here.
                if (poll?.isClosed == false) item(key = "poll") { RoomPoll(poll, state, manager) }
                item(key = "watched") { WatchedInPlayer(state, manager) }
                if (poll?.isClosed == true) item(key = "result") { RoomPoll(poll, state, manager) }
                state.invitation?.let { invitation ->
                    item(key = "invite") {
                        InviteCard(
                            state = state,
                            invitation = invitation,
                            manager = manager,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelHeader(
    state: WatchPartyState.InRoom,
    manager: WatchPartyManager,
    onOpen: (RoomSheet) -> Unit,
) {
    Row(
        modifier = Modifier.padding(start = MaterialTheme.padding.medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        Text(
            text = state.room.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        RoomActionButtons(state, manager, onOpen)
    }
}

@Composable
private fun PanelTabs(selected: PanelTab, state: WatchPartyState.InRoom, onSelect: (PanelTab) -> Unit) {
    SecondaryTabRow(selected.ordinal, containerColor = Color.Transparent) {
        PanelTab.entries.forEach { tab ->
            // Alone, a "1" beside the name would only be confusing.
            val people = state.room.participants.size.takeIf { tab == PanelTab.People && it > 1 }
            Tab(selected = tab == selected, onClick = { onSelect(tab) }, modifier = Modifier.height(TAB_HEIGHT)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                ) {
                    Text(stringResource(tab.text), style = MaterialTheme.typography.labelLarge)
                    if (people != null) PartyTag("$people")
                }
            }
        }
    }
}

@Composable
private fun PanelList(modifier: Modifier, content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(MaterialTheme.padding.medium),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
        content = content,
    )
}

/** What the room watches, and how this device goes along with it. */
@Composable
private fun WatchedInPlayer(state: WatchPartyState.InRoom, manager: WatchPartyManager) {
    PartyCard {
        val content = state.room.content
        val title = content?.fullTitle() ?: state.room.planned?.fullTitle()
        Text(
            text = title ?: stringResource(TLMR.strings.watch_party_nothing_yet),
            style = MaterialTheme.typography.titleMedium,
        )
        if (content != null) StepText(content.episodeText())
        if (!state.isHost && state.following.isWatching) PaceControls(state, manager)
        if (!state.isHost && state.hostVideo !is HostVideo.Available) WrongVideo(state, manager)
        if (state.isHost && state.following == Following.NotShared) {
            FilledTonalButton(onClick = manager::shareAgain, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(TLMR.strings.watch_party_share_again))
            }
        } else if (state.isHost && content != null) {
            OutlinedButton(onClick = manager::stopWatching, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(TLMR.strings.watch_party_stop_watching))
            }
        }
    }
}

/** Creates a room for what is already playing, without leaving the player. */
@Composable
private fun StartInPlayer(state: WatchPartyState, manager: WatchPartyManager, modifier: Modifier) {
    val context = LocalContext.current
    val search by remember { manager.findRooms(flowOf(0)) }.collectAsStateWithLifecycle(RoomSearch())
    var isJoining by rememberSaveable { mutableStateOf(false) }
    var invitation by remember { mutableStateOf<RoomInvitation?>(null) }
    val roomName = stringResource(TLMR.strings.watch_party_default_room_name, manager.userName())
    val options by remember { context.appGraph.watchPartyPreferences.roomOptions() }.collectAsState()
    val noNetwork = stringResource(TLMR.strings.watch_party_no_network)

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(MaterialTheme.padding.large),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
    ) {
        item {
            Text(stringResource(TLMR.strings.watch_party), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(
                    when (state) {
                        is WatchPartyState.Joining if state.isWaitingForApproval ->
                            TLMR.strings.watch_party_waiting_approval

                        is WatchPartyState.Joining -> TLMR.strings.watch_party_joining

                        else -> TLMR.strings.watch_party_start_help
                    },
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Button(
                onClick = {
                    val isCreated = manager.create(roomName, password = "")
                    if (!isCreated) context.toast(noNetwork)
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(TLMR.strings.watch_party_create_here)) }
            StepText(stringResource(options.reach), Modifier.padding(vertical = 4.dp))
            OutlinedButton(onClick = { isJoining = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(TLMR.strings.watch_party_join))
            }
        }
        item { RoomsHeader(TLMR.strings.watch_party_nearby, isSearching = search.isSearching, Modifier.fillMaxWidth()) }
        items(search.rooms, key = NearbyRoom::id) { room ->
            RoomCard(
                room = room.toLobbyRoom(),
                isCompact = true,
                onJoin = {
                    val found = room.invitation
                    if (found.needsPassword) invitation = found else manager.join(found, "")
                },
            )
        }
    }

    if (isJoining) {
        InvitationSheet(
            onDismiss = { isJoining = false },
            onInvitation = {
                isJoining = false
                invitation = it
            },
        )
    }
    invitation?.let { chosen ->
        JoinRoomSheet(
            invitation = chosen,
            userName = manager.userName(),
            onDismiss = { invitation = null },
            onJoin = { password ->
                invitation = null
                manager.join(chosen, password)
            },
        )
    }
}

private const val SHEET_HEIGHT = 0.85f
private val PANEL_WIDTH = 400.dp
private val TAB_HEIGHT = 40.dp
