package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import eu.kanade.tachiyomi.data.watchparty.ChatLine
import eu.kanade.tachiyomi.data.watchparty.PartyRequest
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.room.Poll
import eu.kanade.tachiyomi.ui.watchparty.components.FloatingReactions
import eu.kanade.tachiyomi.ui.watchparty.components.RequestCard
import eu.kanade.tachiyomi.ui.watchparty.poll.RoomPoll
import tachiyomi.presentation.core.components.material.padding

/** What the room watches, who is in it and the chat, side by side when there is room for both. */
@Composable
internal fun PartyRoom(state: WatchPartyState.InRoom, manager: WatchPartyManager, modifier: Modifier = Modifier) {
    RoomShown(manager)
    val showsReachNotice = rememberShowsReachNotice(state)
    val draft = rememberSaveable { mutableStateOf("") }
    BoxWithConstraints(modifier) {
        if (maxWidth >= TWO_PANES_WIDTH) {
            Row {
                val listState = rememberLazyListState()
                ShowNewFirst(state.firstToSee(), listState)
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(MaterialTheme.padding.medium),
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
                ) { roomItems(state, manager, showsReachNotice) }
                VerticalDivider()
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    ChatList(state, Modifier.weight(1f))
                    ChatInput(state, manager, draft = draft)
                }
            }
        } else {
            Column {
                ChatList(state, Modifier.weight(1f), firstToSee = state.firstToSee()) {
                    roomItems(state, manager, showsReachNotice)
                }
                ChatInput(state, manager, draft = draft)
            }
        }
        FloatingReactions(
            manager = manager,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = MaterialTheme.padding.medium, bottom = 72.dp),
        )
    }
}

private fun LazyListScope.roomItems(
    state: WatchPartyState.InRoom,
    manager: WatchPartyManager,
    showsReachNotice: Boolean,
) {
    items(state.requests, key = { it.key() }) { request ->
        RequestCard(request, manager, Modifier.fillMaxWidth().animateItem())
    }
    state.room.poll?.let { poll ->
        item(key = "poll") {
            RoomPoll(poll, state, manager)
        }
    }
    if (showsReachNotice) item(key = "reach") { ReachNotice(state, manager, Modifier.animateItem()) }
    val invitation = state.invitation
    if (state.isHost && invitation != null && state.others.isEmpty()) {
        item(key = INVITE) {
            InviteCard(
                state = state,
                invitation = invitation,
                manager = manager,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    item(key = "watching") { NowWatchingCard(state, manager, Modifier.fillMaxWidth()) }
    item(key = "people") { RoomPeople(state, manager) }
}

/** What someone is waiting for the user to answer, or how to invite people while there is nobody else. */
private fun WatchPartyState.InRoom.firstToSee(): String? =
    requests.firstOrNull()?.key()
        ?: room.poll?.takeUnless(Poll::isClosed)?.id
        ?: INVITE.takeIf { isHost && invitation != null && others.isEmpty() }

/** It goes before everything else, where it would be out of sight, as the list stays at what it was showing. */
@Composable
private fun ShowNewFirst(first: String?, listState: LazyListState) {
    LaunchedEffect(first) { if (first != null) listState.animateScrollToItem(0) }
}

/** A person can ask for both things at once. */
internal fun PartyRequest.key() = "request-$kind-$participantId"

/** Requests to join are already in sight while this is shown, so they aren't notified. */
@Composable
internal fun RoomShown(manager: WatchPartyManager) {
    LifecycleResumeEffect(manager) {
        manager.onRoomShown()
        onPauseOrDispose { manager.onRoomHidden() }
    }
}

/** The messages after [header], always showing the last one. */
@Composable
internal fun ChatList(
    state: WatchPartyState.InRoom,
    modifier: Modifier = Modifier,
    startsAtTheEnd: Boolean = false,
    firstToSee: String? = null,
    header: LazyListScope.() -> Unit = {},
) {
    // The list keeps a position after its last item at the last one.
    val listState = rememberLazyListState(if (startsAtTheEnd && state.feed.isNotEmpty()) Int.MAX_VALUE else 0)
    ShowNewFirst(firstToSee, listState)
    LaunchedEffect(state.feed.lastOrNull()) {
        val last = listState.layoutInfo.totalItemsCount - 1
        // Things that happen don't take away what the user is looking at, only what is written does.
        val isAtTheEnd = (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= last - 1
        if (last >= 0 && (isAtTheEnd || state.feed.lastOrNull() is ChatLine)) listState.animateScrollToItem(last)
    }
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(MaterialTheme.padding.medium),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
    ) {
        header()
        feedItems(state)
    }
}

private val TWO_PANES_WIDTH = 720.dp
private const val INVITE = "invite"
