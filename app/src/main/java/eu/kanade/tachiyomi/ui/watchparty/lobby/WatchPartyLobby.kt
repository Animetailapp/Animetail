package eu.kanade.tachiyomi.ui.watchparty.lobby

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.connection.RoomInvitation
import eu.kanade.tachiyomi.data.watchparty.open.LobbyRoom
import eu.kanade.tachiyomi.data.watchparty.open.LobbyRooms
import eu.kanade.tachiyomi.data.watchparty.open.RoomFilter
import eu.kanade.tachiyomi.data.watchparty.open.RoomSearch
import eu.kanade.tachiyomi.data.watchparty.room.RoomOptions
import eu.kanade.tachiyomi.ui.watchparty.alpha.AlphaNotice
import eu.kanade.tachiyomi.ui.watchparty.components.AnswerCard
import eu.kanade.tachiyomi.ui.watchparty.components.SectionTitle
import eu.kanade.tachiyomi.ui.watchparty.picker.RecentAnimeRow
import eu.kanade.tachiyomi.ui.watchparty.picker.rememberRoomVideo
import eu.kanade.tachiyomi.ui.watchparty.room.StepText
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.update
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import kotlin.time.Duration.Companion.seconds

/** Where rooms are created and found. */
@Composable
internal fun WatchPartyLobby(
    manager: WatchPartyManager,
    onInvitation: (RoomInvitation) -> Unit,
    onOpenAlphaInfo: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var userName by remember { mutableStateOf(manager.userName()) }
    val searches = remember { MutableStateFlow(0) }
    var isPulled by remember { mutableStateOf(false) }
    val nearbyRooms by remember { manager.findRooms(searches) }.collectAsStateWithLifecycle(RoomSearch())
    val friendsPreference = remember { context.appGraph.watchPartyPreferences.friends() }
    val friends by friendsPreference.collectAsState()
    val alphaPreference = remember { context.appGraph.watchPartyPreferences.knowsAlpha() }
    val knowsAlpha by alphaPreference.collectAsState()
    var filter by rememberSaveable { mutableStateOf(RoomFilter.All) }
    var query by rememberSaveable { mutableStateOf("") }
    var detailedRoomId by rememberSaveable { mutableStateOf<String?>(null) }
    val showsOpenRooms = remember { context.appGraph.watchPartyPreferences.showOpenRooms().get() }
    val openRooms by remember { if (showsOpenRooms) manager.findOpenRooms(searches) else emptyFlow() }
        .collectAsStateWithLifecycle(RoomSearch(isSearching = showsOpenRooms))
    val isSearching = nearbyRooms.isSearching || openRooms.isSearching
    val invitations by remember {
        if (showsOpenRooms && manager.canInviteFriends()) manager.findInvitations() else emptyFlow()
    }.collectAsStateWithLifecycle(emptyList())
    var dismissedInvitations by rememberSaveable { mutableStateOf(emptyList<String>()) }

    // Its password isn't kept anywhere, so after starting again it would open the room without it.
    var isCreating by remember { mutableStateOf(false) }
    var guestKey by rememberSaveable { mutableStateOf<String?>(null) }
    var isJoining by rememberSaveable { mutableStateOf(false) }

    val video = rememberRoomVideo(manager)
    val defaultName = stringResource(TLMR.strings.watch_party_default_room_name, userName)
    val noNetwork = stringResource(TLMR.strings.watch_party_no_network)
    fun create(
        name: String,
        password: String = "",
        options: RoomOptions? = null,
        serverIds: Set<String>? = null,
    ): Boolean {
        val isCreated = if (options == null) {
            manager.create(name, password)
        } else {
            manager.create(name, password, options, serverIds)
        }
        if (!isCreated) context.toast(noNetwork)
        return isCreated
    }

    fun enter(invitation: RoomInvitation) {
        if (invitation.needsPassword) onInvitation(invitation) else manager.join(invitation, password = "")
    }

    val hiddenRooms by manager.hiddenRooms.collectAsStateWithLifecycle()
    val rooms = remember(nearbyRooms, openRooms, hiddenRooms) {
        LobbyRooms(nearbyRooms.rooms, openRooms.rooms, hiddenRooms)
    }
    val compactPreference = remember { context.appGraph.watchPartyPreferences.compactRooms() }
    val isCompact by compactPreference.collectAsState()
    val cardsPreference = remember { context.appGraph.watchPartyPreferences.roomsAsCards() }
    val isCards by cardsPreference.collectAsState()
    val view = RoomsView(isCards, isCompact)
    var isChoosingView by rememberSaveable { mutableStateOf(false) }
    val shownRooms = remember(rooms, filter, query) { rooms.shown(filter, query) }
    val roomCounts = remember(rooms, query) { rooms.counts(query) }
    var roomLimit by rememberSaveable(filter, query, isCards, isCompact) {
        mutableIntStateOf(view.roomsAtOnce)
    }
    fun enter(room: LobbyRoom) {
        // Only those of the same network are entered without another question.
        if (room.isNearby) enter(room.invitation) else onInvitation(room.invitation)
    }
    val shownInvitations = invitations.filter { it.invitation.roomId !in dismissedInvitations }
    val columns = view.columnsIn(LocalConfiguration.current.screenWidthDp.coerceAtMost(MAX_CONTENT_WIDTH))
    val listState = rememberLazyListState()
    LaunchedEffect(shownInvitations.size) {
        // The list keeps what was in sight, so the ones that arrive would stay hidden above it.
        if (listState.firstVisibleItemIndex <= shownInvitations.size) listState.animateScrollToItem(0)
    }
    LaunchedEffect(isPulled) {
        if (!isPulled) return@LaunchedEffect
        searches.update { it + 1 }
        // The title of the rooms tells the rest, as some servers take a while to answer.
        delay(PULL_INDICATOR_TIME)
        isPulled = false
    }
    PullRefresh(
        refreshing = isPulled,
        enabled = !isSearching,
        onRefresh = { isPulled = true },
        modifier = modifier,
        indicatorPadding = PaddingValues(top = contentPadding.calculateTopPadding()),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = contentPadding,
            // The rooms go close to each other and to their title, and what isn't a room adds the rest.
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val width = Modifier.widthIn(max = MAX_CONTENT_WIDTH.dp).fillMaxWidth()
            val section = width.padding(top = MaterialTheme.padding.medium)
            if (!knowsAlpha) {
                item(key = "alpha") {
                    AlphaNotice(
                        onOpenInfo = onOpenAlphaInfo,
                        onUnderstood = { alphaPreference.set(true) },
                        modifier = width.animateItem(),
                    )
                }
            }
            items(
                items = shownInvitations,
                key = { "invitation ${it.invitation.roomId}" },
            ) { (friend, invitation) ->
                AnswerCard(
                    name = friend.name,
                    wish = stringResource(TLMR.strings.watch_party_friend_invites, invitation.name),
                    accept = stringResource(TLMR.strings.watch_party_enter_room),
                    refuse = stringResource(TLMR.strings.watch_party_not_now),
                    onAnswer = { accepts ->
                        if (accepts) enter(invitation) else dismissedInvitations += invitation.roomId
                    },
                    modifier = width.animateItem(),
                )
            }
            item(key = "hero") {
                LobbyHero(
                    userName = userName,
                    onRename = {
                        manager.changeUserName(it)
                        userName = manager.userName()
                    },
                    onCreate = {
                        guestKey = null
                        isCreating = true
                    },
                    onJoin = { isJoining = true },
                    modifier = width,
                )
            }
            item(key = "recent") {
                RecentAnimeRow(
                    onChoose = { choice -> video.put(choice) { create(defaultName) } },
                    modifier = section,
                    title = {
                        Column {
                            SectionTitle(stringResource(TLMR.strings.watch_party_start_with))
                            StepText(stringResource(TLMR.strings.watch_party_start_with_summary))
                        }
                    },
                )
            }
            item(key = "friends") {
                FriendsSection(
                    friends = friends,
                    canInvite = manager.canInviteFriends(),
                    rooms = openRooms.rooms,
                    onJoin = { onInvitation(it.toInvitation()) },
                    onCreateTogether = { friend ->
                        guestKey = friend.key
                        isCreating = true
                    },
                    onRemove = { friend -> friendsPreference.set(friends - friend) },
                    modifier = section,
                )
            }
            item(key = "rooms") {
                Column(section) {
                    RoomsTitle(
                        isSearching = isSearching,
                        onSearchAgain = { searches.update { it + 1 } },
                        onOpenView = { isChoosingView = true }.takeUnless { rooms.isEmpty },
                    )
                    if (rooms.isEmpty) {
                        NoRooms()
                    } else {
                        OpenRoomFilters(filter, { filter = it }, roomCounts, query, { query = it })
                        if (shownRooms.isEmpty()) {
                            NoMatchingRooms(
                                filter = filter,
                                query = query,
                                onShowAll = {
                                    filter = RoomFilter.All
                                    query = ""
                                },
                                modifier = Modifier.padding(top = MaterialTheme.padding.small),
                            )
                        }
                    }
                }
            }
            if (isCards) {
                items(
                    items = shownRooms.take(roomLimit).chunked(columns),
                    key = { line -> "rooms ${line.first().id}" },
                    contentType = { "cards" },
                ) { line ->
                    Row(
                        modifier = width.height(IntrinsicSize.Min).animateItem(),
                        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                    ) {
                        line.forEach { room ->
                            RoomTile(
                                room = room,
                                isCompact = isCompact,
                                onJoin = { enter(room) },
                                onDetails = { detailedRoomId = room.id },
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                        repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } else {
                items(shownRooms.take(roomLimit), key = { "room ${it.id}" }, contentType = { "room" }) { room ->
                    RoomCard(
                        room = room,
                        isCompact = isCompact,
                        onJoin = { enter(room) },
                        onDetails = { detailedRoomId = room.id },
                        onHide = { manager.hideRoom(room.id) },
                        modifier = width.animateItem(),
                    )
                }
            }
            if (shownRooms.size > roomLimit) {
                item(key = "more") {
                    MoreRooms(
                        count = (shownRooms.size - roomLimit).coerceAtMost(view.roomsAtOnce),
                        onShow = { roomLimit += view.roomsAtOnce },
                        modifier = width.animateItem(),
                    )
                }
            }
            if (rooms.hiddenCount > 0) {
                item(key = "hidden") {
                    HiddenRooms(rooms.hiddenCount, onShow = manager::showHiddenRooms, modifier = width.animateItem())
                }
            }
            item(key = "how") { HowItWorks(section) }
        }
    }

    if (isCreating) {
        val guest = friends.find { it.key == guestKey }
        CreateRoomSheet(
            userName = userName,
            guestName = guest?.name,
            onDismiss = { isCreating = false },
            onCreate = { room ->
                isCreating = false
                fun open(): Boolean {
                    val isCreated = create(room.name, room.password, room.options, room.serverIds)
                    if (isCreated && guest != null && manager.canInviteFriends()) manager.inviteFriend(guest)
                    return isCreated
                }
                if (room.start == null) open() else video.put(room.start, ::open)
            },
        )
    }
    if (isChoosingView) {
        RoomsViewSheet(
            view = view,
            onChange = {
                cardsPreference.set(it.isCards)
                compactPreference.set(it.isCompact)
            },
            onDismiss = { isChoosingView = false },
        )
    }
    detailedRoomId?.let { id ->
        RoomDetailsSheet(
            room = rooms.find(id),
            onDismiss = { detailedRoomId = null },
            onJoin = {
                detailedRoomId = null
                enter(it)
            },
            onHide = {
                detailedRoomId = null
                manager.hideRoom(id)
            },
        )
    }
    if (isJoining) {
        InvitationSheet(
            onDismiss = { isJoining = false },
            onInvitation = {
                isJoining = false
                onInvitation(it)
            },
        )
    }
}

private val PULL_INDICATOR_TIME = 1.seconds
private const val MAX_CONTENT_WIDTH = 640
