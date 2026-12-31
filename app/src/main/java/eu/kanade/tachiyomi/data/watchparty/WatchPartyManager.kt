package eu.kanade.tachiyomi.data.watchparty

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.data.watchparty.activity.PartyActivity
import eu.kanade.tachiyomi.data.watchparty.connection.LanRooms
import eu.kanade.tachiyomi.data.watchparty.connection.PartyServer
import eu.kanade.tachiyomi.data.watchparty.connection.RoomInvitation
import eu.kanade.tachiyomi.data.watchparty.connection.ServerChoice
import eu.kanade.tachiyomi.data.watchparty.connection.ServerChoices
import eu.kanade.tachiyomi.data.watchparty.episode.ChosenEpisode
import eu.kanade.tachiyomi.data.watchparty.episode.OwnChoice
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisode
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisodeDownload
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisodeFinder
import eu.kanade.tachiyomi.data.watchparty.episode.PartyLibrary
import eu.kanade.tachiyomi.data.watchparty.episode.isSameAs
import eu.kanade.tachiyomi.data.watchparty.episode.localAnimeId
import eu.kanade.tachiyomi.data.watchparty.episode.shiftTo
import eu.kanade.tachiyomi.data.watchparty.friends.Friend
import eu.kanade.tachiyomi.data.watchparty.friends.FriendInvitation
import eu.kanade.tachiyomi.data.watchparty.friends.FriendMailbox
import eu.kanade.tachiyomi.data.watchparty.friends.Friends
import eu.kanade.tachiyomi.data.watchparty.open.NearbyRoom
import eu.kanade.tachiyomi.data.watchparty.open.OpenRoom
import eu.kanade.tachiyomi.data.watchparty.open.OpenRooms
import eu.kanade.tachiyomi.data.watchparty.open.RoomSearch
import eu.kanade.tachiyomi.data.watchparty.open.hostIn
import eu.kanade.tachiyomi.data.watchparty.open.searchingAgain
import eu.kanade.tachiyomi.data.watchparty.open.searchingFor
import eu.kanade.tachiyomi.data.watchparty.open.withDetails
import eu.kanade.tachiyomi.data.watchparty.open.withFriends
import eu.kanade.tachiyomi.data.watchparty.room.BlockedPerson
import eu.kanade.tachiyomi.data.watchparty.room.HostMessage
import eu.kanade.tachiyomi.data.watchparty.room.NewPoll
import eu.kanade.tachiyomi.data.watchparty.room.ParticipantMessage
import eu.kanade.tachiyomi.data.watchparty.room.PlannedAnime
import eu.kanade.tachiyomi.data.watchparty.room.PlayerStatus
import eu.kanade.tachiyomi.data.watchparty.room.RoomOptions
import eu.kanade.tachiyomi.data.watchparty.room.RoomSettings
import eu.kanade.tachiyomi.data.watchparty.room.WatchPartyRoom
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import eu.kanade.tachiyomi.data.watchparty.room.animeKey
import eu.kanade.tachiyomi.data.watchparty.sharing.HostVideo
import eu.kanade.tachiyomi.data.watchparty.sharing.HostVideoSaver
import eu.kanade.tachiyomi.data.watchparty.sharing.PartyVideoServer
import eu.kanade.tachiyomi.data.watchparty.sync.SlowVideoDetector
import eu.kanade.tachiyomi.data.watchparty.sync.SlowVideoHelp
import eu.kanade.tachiyomi.ui.player.cast.CastVideoUrl
import eu.kanade.tachiyomi.ui.player.network.NetworkStreamRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import logcat.LogPriority
import tachiyomi.core.common.preference.getAndSet
import tachiyomi.core.common.util.system.logcat
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

/** The watch party this device is in, if any, and what keeps its player along with it. Used from the main thread. */
@Inject
@SingleIn(AppScope::class)
class WatchPartyManager(
    context: Context,
    private val preferences: WatchPartyPreferences,
    private val episodeFinder: PartyEpisodeFinder,
    private val videoSaver: HostVideoSaver,
    private val episodeDownload: PartyEpisodeDownload,
    private val library: PartyLibrary,
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val lanRooms = LanRooms(appContext)
    private val roomGlimpses = ConcurrentHashMap<String, HostMessage.Glimpse>()

    private val _state = MutableStateFlow<WatchPartyState>(WatchPartyState.None)
    val state: StateFlow<WatchPartyState> = _state.asStateFlow()

    private val _openedInvitation = MutableStateFlow<RoomInvitation?>(null)

    /** The one the user has to accept or dismiss. */
    val openedInvitation: StateFlow<RoomInvitation?> = _openedInvitation.asStateFlow()

    private val _reactions = MutableSharedFlow<PartyReaction>(extraBufferCapacity = 16)
    val reactions: SharedFlow<PartyReaction> = _reactions.asSharedFlow()

    private val _news = MutableSharedFlow<FeedLine>(extraBufferCapacity = 16)

    /** What the others say and do, as it happens. */
    val news: SharedFlow<FeedLine> = _news.asSharedFlow()

    private val _hostVideoChanges = MutableSharedFlow<NetworkStreamRequest>(extraBufferCapacity = 1)

    /** The next videos of the host, for a player that is already watching from its device. */
    val hostVideoChanges: SharedFlow<NetworkStreamRequest> = _hostVideoChanges.asSharedFlow()

    private val _hostVideoToOpen = MutableStateFlow<NetworkStreamRequest?>(null)

    /** The video this user asked for, once the host accepts, until [onHostVideoOpened]. */
    val hostVideoToOpen = _hostVideoToOpen.asStateFlow()

    private val _episodeChanges = MutableSharedFlow<PartyEpisode.Found>(extraBufferCapacity = 1)

    /** The episodes the player has to open to stay with the room. */
    val episodeChanges: SharedFlow<PartyEpisode.Found> = _episodeChanges.asSharedFlow()

    private val _hiddenRooms = MutableStateFlow(emptySet<String>())

    /** The ids of those the user doesn't want to see. Until the app is closed, as rooms don't last much longer. */
    val hiddenRooms = _hiddenRooms.asStateFlow()

    private val _invitedFriends = MutableStateFlow(emptySet<String>())

    /** The keys of those who are being invited to the room of this user. */
    val invitedFriends = _invitedFriends.asStateFlow()
    private val invitingScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var session: PartySession? = null
    private var playbackJob: Job? = null
    private var secretJob: Job? = null
    private var rejoin: (() -> Unit)? = null

    /** Each player with what it has open, which is null until it's known. */
    private val players = linkedMapOf<PartyPlayer, PartyEntry?>()
    private val player: PartyPlayer? get() = players.keys.find(PartyPlayer::isCasting) ?: players.keys.lastOrNull()
    private val entry: PartyEntry? get() = player?.let(players::get)

    /** The last one of the player, as it goes on being shared while it's cast. */
    private var lastVideo: Pair<Long, PlayedVideo>? = null
    private var follower = PartyFollower()
    private val slowVideo = SlowVideoDetector()
    private var checkedEntry: PartyEntry? = null
    private var movedSequence: Long? = null
    private var movedAtMillis = 0L
    private var searchJob: Job? = null
    private var searchedContent: WatchedContent? = null
    private var searchedPlan: PlannedAnime? = null
    private var savingJob: Job? = null

    /** Whether the anime of this host's room was moved to a secret category after telling it. */
    private var isRoomSecret = false

    /** What the room watches when the user said that it's the same as what is playing here. */
    private var confirmedContent: WatchedContent? = null

    /** What the user confirmed, by the title the room gives it, so the next episodes are found alone. */
    private val ownChoices = mutableMapOf<String, OwnChoice>()

    /** What the host took out of the room while it was still open here, so it doesn't come back by itself. */
    private var removedEpisodeId: Long? = null

    /** The player is on its way to what the room watches, unless the user opens something else. */
    private var isChangingEpisode = false

    /** Those opened during that change, as the room may move on before the first one loads. */
    private val openedEpisodeIds = mutableListOf<Long>()

    private val _isChoosingTitle = MutableStateFlow(false)

    /** Whether a guest went to the rest of the app to find what the room watches. Coming back ends it. */
    val isChoosingTitle: StateFlow<Boolean> = _isChoosingTitle.asStateFlow()

    fun startChoosingTitle() {
        _isChoosingTitle.value = true
    }

    fun stopChoosingTitle() {
        _isChoosingTitle.value = false
    }

    private val _visibleRooms = MutableStateFlow(0)

    /** How many places show the room right now, where a notification would repeat what is on screen. */
    val visibleRooms: StateFlow<Int> = _visibleRooms.asStateFlow()

    fun onRoomShown() {
        _isChoosingTitle.value = false
        _visibleRooms.update { it + 1 }
    }

    fun onRoomHidden() = _visibleRooms.update { it - 1 }

    /** What the others see this user as: the chosen name, or the one of the device. */
    fun userName(): String = preferences.userName().get().ifBlank {
        Settings.Global.getString(appContext.contentResolver, Settings.Global.DEVICE_NAME)?.trim()?.ifEmpty { null }
            ?: Build.MODEL
    }

    /** Also tells the room, when there is one. */
    fun changeUserName(name: String) {
        preferences.userName().set(name)
        send(ParticipantMessage.Rename(userName()))
    }

    /** The rooms of the local network and what they watch, looking for them again with each value of [searches]. */
    fun findRooms(searches: Flow<Int>): Flow<RoomSearch<NearbyRoom>> =
        searches.searchingAgain(RoomInvitation::roomId) { lanRooms.find().searchingFor(NEARBY_SEARCH_TIME) }
            .withDetails(roomGlimpses)
            .combine(preferences.friends().changes()) { found, friends ->
                val rooms = found.rooms.map { it.copy(friend = it.listing?.hostIn(friends, it.id)) }
                found.copy(rooms = rooms.sortedBy { it.friend == null })
            }
            .flowOn(Dispatchers.Default)

    /**
     * @param serverIds those only this room uses, see [ServerChoices.idOf]. Null for the ones that are on.
     * @return false when nobody could reach the room: there is no local network, and it isn't open to others.
     */
    fun create(
        name: String,
        password: String,
        options: RoomOptions = preferences.roomOptions().get(),
        serverIds: Set<String>? = null,
    ): Boolean {
        val address = CastVideoUrl.localIpAddress(appContext)
        if (address == null && !options.invitesOnline) return false
        val servers = ServerChoices.forRoom(serverChoices(), serverIds, hasPassword = password.isNotEmpty())
        leave()
        preferences.roomOptions().set(options)
        start(
            HostSession(
                scope = scope,
                events = events,
                lanRooms = lanRooms,
                address = address,
                startsWithServers = servers.takeIf { options.invitesOnline },
                context = appContext,
                name = name,
                userName = userName(),
                password = password,
                startsDiscoverable = options.isDiscoverable,
                startsListed = options.isListed,
                blocked = blockedPeople,
                friends = friends,
                settings = options.settings,
                videoServer = PartyVideoServer(appContext),
                sharesVideo = preferences.shareVideo()::get,
            ),
        )
        return true
    }

    private fun serverChoices(): List<ServerChoice> = ServerChoices.parse(preferences.servers().get())

    private fun enabledServers(): List<PartyServer> =
        serverChoices().filter(ServerChoice::isEnabled).map(ServerChoice::server)

    /** Changes the rules of the room of this device, and what the next one starts with. */
    fun changeRoomSettings(settings: RoomSettings) {
        asHost { changeSettings(settings) }
        // Nobody could enter the next one.
        preferences.roomOptions().getAndSet { it.copy(settings = settings.copy(isLocked = false)) }
    }

    fun setDiscoverable(isDiscoverable: Boolean) {
        asHost { setDiscoverable(isDiscoverable) }
        preferences.roomOptions().getAndSet { it.copy(isDiscoverable = isDiscoverable) }
    }

    /**
     * Changes the servers of the room of this device, and not those of the next ones.
     *
     * @param serverIds null for the ones that are on.
     */
    fun setServers(invitesOnline: Boolean, serverIds: Set<String>?) {
        val invitation = (_state.value as? WatchPartyState.InRoom)?.invitation ?: return
        val servers = ServerChoices.forRoom(serverChoices(), serverIds, invitation.needsPassword)
        asHost { setServers(servers.takeIf { invitesOnline }) }
        preferences.roomOptions().getAndSet { it.copy(invitesOnline = invitesOnline) }
    }

    fun setListed(isListed: Boolean) {
        asHost { setListed(isListed) }
        preferences.roomOptions().getAndSet { it.copy(isListed = isListed) }
    }

    /** Tells the room which anime comes next, see [PartyLibrary.plan][eu.kanade.tachiyomi.data.watchparty.episode.PartyLibrary.plan]. */
    fun plan(anime: PlannedAnime, episode: PartyEpisode.Planned) = replaceVideo(anime, episode)

    /** Takes the video out of the room, to choose again as if it had just been created. */
    fun stopWatching() = replaceVideo(null, PartyEpisode.None)

    private fun replaceVideo(planned: PlannedAnime?, episode: PartyEpisode) {
        val hosting = session as? HostSession ?: return
        removedEpisodeId = entry?.episodeId
        hosting.plan(planned)
        hosting.onEpisode(episode)
    }

    /** Puts what is open here back in the room, after [stopWatching]. */
    fun shareAgain() {
        removedEpisodeId = null
    }

    /** The rooms anyone can enter in the servers of the user, asking them again with each value of [searches]. */
    fun findOpenRooms(searches: Flow<Int>): Flow<RoomSearch<OpenRoom>> =
        searches.searchingAgain(OpenRoom::id) { OpenRooms(enabledServers()).find() }
            .combine(preferences.friends().changes()) { found, friends ->
                found.copy(rooms = found.rooms.withFriends(friends))
            }
            .flowOn(Dispatchers.Default)

    fun hideRoom(roomId: String) = _hiddenRooms.update { it + roomId }

    fun showHiddenRooms() {
        _hiddenRooms.value = emptySet()
    }

    private val blockedPeople = object : BlockedPeople {
        override fun contains(deviceId: String) = preferences.blockedPeople().get().any { it.deviceId == deviceId }

        override fun add(person: BlockedPerson) {
            preferences.blockedPeople().getAndSet { people ->
                people.filterNot { it.deviceId == person.deviceId } + person
            }
        }
    }

    private val friends = object : Friends {
        override fun ownKey() = preferences.friendKey()

        override fun all() = preferences.friends().get()

        override fun add(friend: Friend) {
            preferences.friends().getAndSet { friends -> friends.filterNot { it.key == friend.key } + friend }
        }

        override fun remove(friend: Friend) {
            preferences.friends().getAndSet { friends -> friends.filterNot { it.key == friend.key } }
        }
    }

    private val mailbox = FriendMailbox(friends)

    /** The invitations that arrive from friends. */
    fun findInvitations(): Flow<List<FriendInvitation>> = mailbox.received().flowOn(Dispatchers.IO)

    /** Whether invitations reach friends by themselves, which needs the public servers. */
    fun canInviteFriends(): Boolean = PartyServer.Public in enabledServers()

    /** Invites [friend] to the room of this user until they enter, also when it's still opening. */
    fun inviteFriend(friend: Friend) {
        if (friend.key in _invitedFriends.value) return
        _invitedFriends.update { it + friend.key }
        invitingScope.launch {
            try {
                val sending = launch(Dispatchers.IO) { mailbox.send(friend, ::invitationToSend) }
                val arrival = launch {
                    state.first { it is WatchPartyState.InRoom && it.hasInside(friend) }
                    sending.cancel()
                }
                sending.join()
                arrival.cancel()
            } finally {
                _invitedFriends.update { it - friend.key }
            }
        }
    }

    private fun invitationToSend(): RoomInvitation? =
        (_state.value as? WatchPartyState.InRoom)?.takeIf { it.isReachableOnline != false }?.invitation

    fun askToBeFriends(participantId: String) {
        session?.askToBeFriends(participantId)
    }

    fun removeFriend(participantId: String) {
        session?.removeFriend(participantId)
    }

    /** @param invitation null to dismiss it. */
    fun openInvitation(invitation: RoomInvitation?) {
        val currentRoom = (_state.value as? WatchPartyState.InRoom)?.room
        _openedInvitation.value = invitation?.takeIf { it.roomId != currentRoom?.id }
    }

    fun join(invitation: RoomInvitation, password: String) {
        leave()
        _state.value = WatchPartyState.Joining(invitation.name)
        val deviceId = preferences.deviceId()
        val entered =
            ParticipantSession(scope, events, friends, invitation, ::userName, deviceId, password, appContext)
        rejoin = { join(entered.invitation, password) }
        start(entered)
        // The host may take long to accept, and it can't be started once the app is in the background.
        WatchPartyService.start(appContext)
    }

    private fun start(started: PartySession) {
        session = started
        follower = PartyFollower()
        slowVideo.reset()
        confirmedContent = null
        searchedContent = null
        searchedPlan = null
        removedEpisodeId = null
        isChangingEpisode = false
        started.start()
        playbackJob = scope.launch {
            while (isActive) {
                synchronizePlayer()
                delay(SYNC_INTERVAL_MILLIS)
            }
        }
        isRoomSecret = false
        secretJob = if (started is HostSession) scope.launch { followSecrecy() } else null
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun followSecrecy() {
        state.map { (it as? WatchPartyState.InRoom)?.episode?.localAnimeId }
            .distinctUntilChanged()
            .flatMapLatest { it?.let(library::isSecret) ?: flowOf(false) }
            .collect { isRoomSecret = it }
    }

    /** Leaves the room, which ends for everyone when this device is its host. */
    fun leave() {
        openInvitation(null)
        end(WatchPartyState.None)
    }

    private fun end(state: WatchPartyState) {
        playbackJob?.cancel()
        secretJob?.cancel()
        searchJob?.cancel()
        savingJob?.cancel()
        invitingScope.coroutineContext.cancelChildren()
        restoreSpeed()
        session?.close()
        session = null
        _state.value = state
    }

    /** Following the room may have left the player slightly faster or slower. */
    private fun restoreSpeed() {
        val inRoom = _state.value as? WatchPartyState.InRoom ?: return
        val speed = inRoom.room.playback?.speed ?: return
        val hasFollowed = inRoom.following == Following.Synced || inRoom.following == Following.Paused
        if (!inRoom.isHost && hasFollowed) player?.setSpeed(speed)
    }

    /** Enters again the last room this user joined. */
    fun joinAgain() {
        rejoin?.invoke()
    }

    fun dismissEnd() {
        if (_state.value is WatchPartyState.Ended) _state.value = WatchPartyState.None
    }

    fun send(message: ParticipantMessage) {
        session?.send(message)
    }

    fun startPoll(poll: NewPoll) {
        if (session is HostSession) asHost { startPoll(poll) } else send(ParticipantMessage.StartPoll(poll))
    }

    /** What only the host can do. Does nothing for the others. */
    fun asHost(action: HostActions.() -> Unit) {
        (session as? HostSession)?.let(action)
    }

    /** @return where a computer of this network can open the video of the host, null when it can't. */
    suspend fun linkForComputer(): String? = (session as? HostSession)?.linkForComputer()

    fun answer(request: PartyRequest, accept: Boolean) {
        val id = request.participantId
        when (request.kind) {
            RequestKind.Join -> asHost { answerJoinRequest(id, accept) }
            RequestKind.Video -> asHost { answerVideoRequest(id, accept) }
            RequestKind.Friend -> if (accept) askToBeFriends(id) else session?.refuseToBeFriends(id)
        }
    }

    /** @param entry null until it's known what is playing. */
    fun attach(player: PartyPlayer, entry: PartyEntry?) {
        if (player in players && players[player] == entry) return
        change { players[player] = entry }
    }

    fun detach(player: PartyPlayer) {
        if (player.isCasting && player === this.player) restoreSpeed()
        if (player in players) change { players -= player }
    }

    private fun change(update: () -> Unit) {
        val (playerBefore, entryBefore) = player to entry
        update()
        if (player === playerBefore && entry == entryBefore) return
        val episodeId = entry?.episodeId
        if (episodeId != removedEpisodeId) removedEpisodeId = null
        if (episodeId != null && episodeId != entryBefore?.episodeId) {
            confirmedContent = null
            if (episodeId !in openedEpisodeIds) isChangingEpisode = false
        }
        if (player == null) isChangingEpisode = false
        follower.resume()
    }

    /** Goes along with the room although it seems to watch something else. */
    fun followAnyway() {
        val roomContent = (_state.value as? WatchPartyState.InRoom)?.room?.content ?: return
        val entry = entry ?: return
        confirmedContent = roomContent
        ownChoices[roomContent.animeKey()] =
            OwnChoice(
                entry.animeId,
                roomContent.shiftTo(entry.content.episodeNumber),
                ChosenEpisode(roomContent, entry.episodeId),
            )
        follower.resume()
    }

    /** Where the host is, for whoever joins it on another device. Null when this one is the host or it can't be told. */
    fun hostPositionMillis(): Long? {
        val inRoom = (_state.value as? WatchPartyState.InRoom)?.takeIf { !it.isHost } ?: return null
        val offset = session?.hostClockOffsetMillis ?: return null
        return inRoom.room.playback?.positionAt(SystemClock.elapsedRealtime() + offset)
    }

    /**
     * Where the room of this host is in the episode, for its player to go on from there and not take everyone back.
     * Null when it isn't what the room watches, or it's over.
     */
    fun roomPositionMillis(episodeId: Long): Long? {
        val inRoom = (_state.value as? WatchPartyState.InRoom)?.takeIf { it.isHost } ?: return null
        if (inRoom.room.content == null || (inRoom.episode as? PartyEpisode.Found)?.episodeId != episodeId) return null
        val position = inRoom.room.playback?.positionAt(SystemClock.elapsedRealtime()) ?: return null
        val duration = inRoom.room.content.durationMillis ?: return position
        return position.takeIf { it < duration - ENDING_MILLIS }
    }

    /** Whether the player of this device already has what the room watches, so opening it again would only stop it. */
    fun isOpenInPlayer(episodeId: Long): Boolean {
        val content = (_state.value as? WatchPartyState.InRoom)?.room?.content ?: return false
        val player = player?.takeUnless(PartyPlayer::isCasting) ?: return false
        val own = entry?.takeIf { it.episodeId == episodeId } ?: return false
        return own.content.isSameAs(content) && player.snapshot()?.isLoading == false
    }

    /** Goes back to where the others are, after pausing or going at another pace. */
    fun resumeFollowing() = follower.resume()

    fun onSlowVideoAnswered() = slowVideo.onAnswered(SystemClock.elapsedRealtime())

    /** Leaves this player to its user, also in the next rooms. */
    fun stopKeepingUp() = preferences.keepUpWithHost().set(false)

    fun downloadOpenEpisode() {
        val episodeId = entry?.takeIf { it.streamUrl == null }?.episodeId ?: return
        scope.launch { episodeDownload.start(episodeId) }
    }

    private fun PlannedAnime.animeKey() = "${seriesTitle.orEmpty()}|$title"

    /** Looks for what the room watches as soon as it changes, so it only takes a tap to open it. */
    private fun findEpisode(inRoom: WatchPartyState.InRoom) {
        if (inRoom.isHost) return
        val content = inRoom.room.content
        if (content == null) {
            findPlanned(inRoom.room.planned)
            return
        }
        if (searchedContent?.isSameAs(content) == true) return
        val wasWatching = player != null && (inRoom.following.isWatching || isChangingEpisode)
        // Whoever watches from the device of the host goes on there, see [onHostVideo].
        val isFromHost = entry?.streamUrl != null
        search(content, opensIt = wasWatching && !isFromHost && preferences.followEpisodes().get())
    }

    private fun findPlanned(planned: PlannedAnime?, isAgain: Boolean = false) {
        if (!isAgain && planned == searchedPlan && searchedContent == null) return
        searchedPlan = planned
        searchedContent = null
        isChangingEpisode = false
        searchJob?.cancel()
        if (planned == null) {
            session?.onEpisode(PartyEpisode.None)
            return
        }
        searchJob = scope.launch {
            session?.onEpisode(PartyEpisode.Searching)
            val episode = episodeFinder.findPlanned(planned, ownChoices[planned.animeKey()]?.animeId)
            session?.onEpisode(episode)
            suggest(episode, planned.seriesTitle ?: planned.title, planned.sourceId)
        }
    }

    fun searchAgain() {
        val room = (_state.value as? WatchPartyState.InRoom)?.takeIf { !it.isHost }?.room ?: return
        val content = room.content
        if (content == null) findPlanned(room.planned, isAgain = true) else search(content, opensIt = false)
    }

    /** The user says that [animeId] is what the room watches, so its episode is found there, and the next ones too. */
    fun chooseAnime(animeId: Long) {
        val room = (_state.value as? WatchPartyState.InRoom)?.takeIf { !it.isHost }?.room ?: return
        val key = room.content?.animeKey() ?: room.planned?.animeKey() ?: return
        ownChoices[key] = OwnChoice(animeId)
        searchChosen(room)
    }

    /** The same with an episode, for when the source numbers them in another way. */
    fun chooseEpisode(animeId: Long, episodeId: Long) {
        val before = (_state.value as? WatchPartyState.InRoom)?.takeIf { !it.isHost }?.room ?: return
        val content = before.content ?: return
        scope.launch {
            ownChoices[content.animeKey()] = episodeFinder.choiceOf(animeId, episodeId, content)
            val room = (_state.value as? WatchPartyState.InRoom)?.room?.takeIf { it.id == before.id } ?: return@launch
            // The room may have gone on meanwhile, and the choice is good for that too.
            searchChosen(room)
        }
    }

    private fun searchChosen(room: WatchPartyRoom) {
        confirmedContent = null
        val content = room.content
        if (content == null) {
            findPlanned(room.planned, isAgain = true)
            return
        }
        // Whoever has a player open sees the change there, except with the video of the host.
        search(content, opensIt = player != null && entry?.streamUrl == null)
    }

    /** Whether the user can open that in the player, as the host may not let the others watch something else. */
    suspend fun mayOpen(animeId: Long, episodeId: Long): Boolean {
        val inRoom = (_state.value as? WatchPartyState.InRoom)?.takeIf { it.isHeldToRoom } ?: return true
        val content = inRoom.room.content ?: return true
        val isFound = (inRoom.episode as? PartyEpisode.Found)?.episodeId == episodeId
        return isFound || episodeId in openedEpisodeIds || episodeFinder.isSame(animeId, episodeId, content)
    }

    /** The same for a link, as the only one of the room is the video its host shares. */
    fun mayOpen(request: NetworkStreamRequest): Boolean {
        val inRoom = (_state.value as? WatchPartyState.InRoom)?.takeIf { it.isHeldToRoom } ?: return true
        return inRoom.isWaitingFor(request)
    }

    /** Whether the room still watches [episode], for a player that couldn't open it when it was told. */
    fun isStillWanted(episode: PartyEpisode.Found): Boolean =
        (_state.value as? WatchPartyState.InRoom)?.episode == episode

    fun isStillWanted(request: NetworkStreamRequest): Boolean =
        (_state.value as? WatchPartyState.InRoom)?.isWaitingFor(request) == true

    private fun WatchPartyState.InRoom.isWaitingFor(request: NetworkStreamRequest) =
        (hostVideo as? HostVideo.Available)?.request?.url == request.url

    /** Shows what looks like it when it isn't here, as titles change from one source to another. */
    private suspend fun suggest(episode: PartyEpisode, title: String, sourceId: Long?) {
        if (episode !is PartyEpisode.NotFound) return
        session?.onEpisode(episode.copy(suggestions = episodeFinder.suggest(title, sourceId)))
    }

    private fun search(content: WatchedContent, opensIt: Boolean) {
        val choice = ownChoices[content.animeKey()]
        searchedContent = content
        if (!isChangingEpisode) openedEpisodeIds.clear()
        isChangingEpisode = opensIt
        searchJob?.cancel()
        searchJob = scope.launch {
            session?.onEpisode(PartyEpisode.Searching)
            val episode = episodeFinder.find(content, choice)
            session?.onEpisode(episode)
            if (episode !is PartyEpisode.Found) {
                isChangingEpisode = false
                suggest(episode, content.seriesTitle ?: content.title, content.sourceId)
                return@launch
            }
            if (!isChangingEpisode) return@launch
            // What it was told to open last counts, as the player may still be at an earlier one.
            if (episode.episodeId == (openedEpisodeIds.lastOrNull() ?: entry?.episodeId)) return@launch
            openedEpisodeIds += episode.episodeId
            if (player?.open(episode) != true) _episodeChanges.tryEmit(episode)
        }
    }

    /** Asks the host to watch from its device, for whoever doesn't have the episode. */
    fun askForVideo() {
        (session as? ParticipantSession)?.askForVideo()
    }

    fun stopAskingForVideo() {
        (session as? ParticipantSession)?.stopAskingForVideo()
    }

    /** Keeps the file of the host in this device, where it's found like any other episode. */
    fun saveHostVideo() {
        val inRoom = _state.value as? WatchPartyState.InRoom ?: return
        val video = inRoom.hostVideo as? HostVideo.Available ?: return
        val content = inRoom.room.content ?: return
        if (savingJob?.isActive == true) return
        val canceled = savingJob
        savingJob = scope.launch {
            session?.onSaving(SavingState.Copying(0))
            // It may still be removing the same file.
            canceled?.join()
            try {
                videoSaver.save(video, content) { percentage ->
                    launch { session?.onSaving(SavingState.Copying(percentage)) }
                }
                session?.onSaving(SavingState.None)
                searchAgain()
            } catch (e: IOException) {
                ensureActive()
                logcat(LogPriority.WARN, e) { "The video of the host wasn't saved" }
                session?.onSaving(SavingState.Failed)
            }
        }
    }

    fun cancelSaving() {
        savingJob?.cancel()
        session?.onSaving(SavingState.None)
    }

    private fun onHostVideo(before: HostVideo?, now: HostVideo) {
        if (now !is HostVideo.Available) _hostVideoToOpen.value = null
        if (now !is HostVideo.Available || before == now) return
        val isAwaited = (before as? HostVideo.Waiting)?.opensWhenReady == true
        val isFollowed = entry?.streamUrl != null && preferences.followEpisodes().get()
        when {
            player != null -> if (isAwaited || isFollowed) _hostVideoChanges.tryEmit(now.request)
            isAwaited -> _hostVideoToOpen.value = now.request
        }
    }

    fun onHostVideoOpened() {
        _hostVideoToOpen.value = null
    }

    private fun synchronizePlayer() {
        val inRoom = _state.value as? WatchPartyState.InRoom ?: return
        val player = player
        val snapshot = player?.snapshot()
        val session = session ?: return
        val following = when {
            session is HostSession -> host(session, snapshot)
            player == null || snapshot == null -> Following.NoPlayer
            else -> follow(session, inRoom, player, snapshot)
        }
        if (following == Following.OtherContent) restoreSpeed()
        if (session !is HostSession && following.isWatching) isChangingEpisode = false
        val help = if (session is HostSession) emptySet() else slowVideoHelp(session, inRoom, following, snapshot)
        session.onFollowing(following, isCasting = player?.isCasting == true, slowVideoHelp = help)
        if (session !is HostSession) report(session, following, snapshot)
    }

    /** What to suggest when the network is what keeps this video from going with the room. */
    private fun slowVideoHelp(
        session: PartySession,
        inRoom: WatchPartyState.InRoom,
        following: Following,
        snapshot: PlayerSnapshot?,
    ): Set<SlowVideoHelp> {
        val entry = entry
        val playback = inRoom.room.playback
        val now = SystemClock.elapsedRealtime()
        if (entry != checkedEntry) {
            checkedEntry = entry
            slowVideo.reset()
        }
        if (playback?.sequence != movedSequence) {
            movedSequence = playback?.sequence
            movedAtMillis = now
        }
        val keepsUp = following == Following.Synced
        val isFromNetwork = entry != null && !entry.isDownloaded && player?.isCasting != true
        if (snapshot == null || entry == null || playback?.isPlaying != true || !isFromNetwork ||
            !(keepsUp || following == Following.OwnPace) || !preferences.suggestWhenSlow().get()
        ) {
            slowVideo.reset()
            return emptySet()
        }
        val hostMillis = session.hostClockOffsetMillis?.plus(now)
        val isSlow = slowVideo.check(
            nowMillis = now,
            isLoading = snapshot.isLoading,
            isExpected = now - movedAtMillis < MOVE_MARGIN_MILLIS,
            millisBehind = hostMillis?.takeIf { keepsUp }?.let { playback.positionAt(it) - snapshot.positionMillis },
        )
        if (!isSlow) return emptySet()
        return buildSet {
            // The video of the host has no other servers, and is saved from the room.
            if (entry.streamUrl == null) {
                add(SlowVideoHelp.OtherServer)
                add(SlowVideoHelp.Download)
            }
            if (keepsUp) add(SlowVideoHelp.OwnPace)
        }
    }

    private fun isWatchingFromHost(inRoom: WatchPartyState.InRoom): Boolean {
        val streamUrl = entry?.streamUrl ?: return false
        return (inRoom.hostVideo as? HostVideo.Available)?.request?.url == streamUrl
    }

    /** What is private is only told to be something else, never what. */
    private fun report(session: PartySession, following: Following, snapshot: PlayerSnapshot?) {
        val status = when {
            // The player is open and still loading its video.
            player != null && (snapshot == null || entry == null) -> PlayerStatus.Loading

            following == Following.NoPlayer -> PlayerStatus.NoPlayer

            following.isUntold -> PlayerStatus.OtherContent

            following == Following.Paused -> PlayerStatus.PausedAlone

            snapshot?.isLoading == true -> PlayerStatus.Loading

            snapshot?.isPlaying == true -> PlayerStatus.Playing

            else -> PlayerStatus.Paused
        }
        val isShared = following.isWatching
        val sharedEntry = entry?.takeIf { isShared && !it.isPrivate }
        session.reportStatus(
            status = status,
            player = snapshot.takeIf { isShared },
            sourceName = sharedEntry?.sharedSourceName(),
            isDownloaded = sharedEntry?.isDownloaded == true,
            otherContent = entry?.takeIf { following == Following.OtherContent && mayBeTold(it) }?.content,
        )
    }

    private fun mayBeTold(entry: PartyEntry) = !entry.isPrivate && preferences.tellOtherContent().get()

    private fun PartyEntry.sharedSourceName(): String {
        val inRoom = _state.value as? WatchPartyState.InRoom
        return if (inRoom != null && isWatchingFromHost(inRoom)) inRoom.hostName else content.sourceName
    }

    private fun host(session: HostSession, snapshot: PlayerSnapshot?): Following {
        val entry = entry
        val following = when {
            snapshot == null || entry == null -> Following.NoPlayer
            entry.episodeId == removedEpisodeId -> Following.NotShared
            entry.isPrivate || isRoomSecret -> Following.Private
            else -> Following.Synced
        }
        // Before the playback, as it tells whether the room stops because of a pause or something else.
        report(session, following, snapshot)
        val told = (_state.value as? WatchPartyState.InRoom)?.room?.content
        if (isRoomSecret || (entry != null && entry.revealedBy(told))) {
            // Hiding it isn't enough, as leaving the player would tell it again.
            session.plan(null)
            session.onEpisode(PartyEpisode.None)
        }
        if (snapshot == null || entry == null || following != Following.Synced) {
            session.onVideo(null)
            session.onPlayerGone()
            return following
        }
        session.onPlayer(snapshot, entry.content)
        // While it loads, the player may still hold the video of the previous episode.
        if (!snapshot.isLoading) {
            player?.video()?.let { lastVideo = entry.episodeId to it }
            session.onVideo(lastVideo?.takeIf { it.first == entry.episodeId }?.second)
        }
        session.onEpisode(PartyEpisode.Found(entry.animeId, entry.episodeId, entry.content.sourceName, entry.cover))
        return following
    }

    private fun follow(
        session: PartySession,
        inRoom: WatchPartyState.InRoom,
        player: PartyPlayer,
        snapshot: PlayerSnapshot,
    ): Following {
        if (!isRoomContent(inRoom)) return Following.OtherContent
        val playback = inRoom.room.playback ?: return Following.Synced
        val offset = session.hostClockOffsetMillis ?: return Following.Synced
        val hostMillis = SystemClock.elapsedRealtime() + offset
        val canKeepUp = player.canChangeSpeed || playback.speed == 1f
        if (!canKeepUp || !preferences.keepUpWithHost().get()) {
            follower.goAtOwnPace(playback, player, snapshot, hostMillis)
            return Following.OwnPace
        }
        val wasMovedByUser = follower.follow(playback, player, snapshot, hostMillis)
        if (wasMovedByUser) session.onActivity(PartyActivity.OnlyHostMoves(inRoom.hostName))
        return if (follower.isPausedByUser) Following.Paused else Following.Synced
    }

    private fun isRoomContent(inRoom: WatchPartyState.InRoom): Boolean {
        val roomContent = inRoom.room.content ?: return false
        val own = entry ?: return false
        return roomContent.isSameAs(own.content) ||
            confirmedContent?.isSameAs(roomContent) == true ||
            isWatchingFromHost(inRoom) ||
            (inRoom.episode as? PartyEpisode.Found)?.episodeId == own.episodeId
    }

    private val events = object : PartySession.Events {
        override fun onState(state: WatchPartyState) {
            if (state is WatchPartyState.Ended) {
                end(state)
                return
            }
            val hostVideo = (_state.value as? WatchPartyState.InRoom)?.hostVideo
            val hasEntered = state is WatchPartyState.InRoom && _state.value !is WatchPartyState.InRoom
            _state.value = state
            if (hasEntered) WatchPartyService.start(appContext)
            if (state is WatchPartyState.InRoom) {
                findEpisode(state)
                onHostVideo(hostVideo, state.hostVideo)
            }
        }

        override fun onFeedLine(line: FeedLine) {
            _news.tryEmit(line)
        }

        override fun onReaction(reaction: PartyReaction) {
            _reactions.tryEmit(reaction)
        }
    }

    private companion object {
        /** What is left of a video that is considered over. */
        const val ENDING_MILLIS = 5_000L
        const val SYNC_INTERVAL_MILLIS = 500L

        const val MOVE_MARGIN_MILLIS = 5_000L
        val NEARBY_SEARCH_TIME = 4.seconds
    }
}
