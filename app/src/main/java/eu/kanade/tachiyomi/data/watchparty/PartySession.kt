package eu.kanade.tachiyomi.data.watchparty

import android.content.Context
import android.os.SystemClock
import eu.kanade.tachiyomi.data.watchparty.activity.PartyActivity
import eu.kanade.tachiyomi.data.watchparty.activity.PartyActivityTracker
import eu.kanade.tachiyomi.data.watchparty.connection.InvitationLink
import eu.kanade.tachiyomi.data.watchparty.connection.LanAddress
import eu.kanade.tachiyomi.data.watchparty.connection.LanRooms
import eu.kanade.tachiyomi.data.watchparty.connection.NetworkChanges
import eu.kanade.tachiyomi.data.watchparty.connection.OnlineDoors
import eu.kanade.tachiyomi.data.watchparty.connection.PartyServer
import eu.kanade.tachiyomi.data.watchparty.connection.RoomConnector
import eu.kanade.tachiyomi.data.watchparty.connection.RoomInvitation
import eu.kanade.tachiyomi.data.watchparty.connection.RoomKeys
import eu.kanade.tachiyomi.data.watchparty.connection.RoomLink
import eu.kanade.tachiyomi.data.watchparty.connection.RoomServer
import eu.kanade.tachiyomi.data.watchparty.connection.SecureChannel
import eu.kanade.tachiyomi.data.watchparty.connection.VideoTunnel
import eu.kanade.tachiyomi.data.watchparty.connection.WrongHostException
import eu.kanade.tachiyomi.data.watchparty.connection.WrongPasswordException
import eu.kanade.tachiyomi.data.watchparty.connection.direct.NoDirectConnectionException
import eu.kanade.tachiyomi.data.watchparty.connection.syncplay.SyncplayPlace
import eu.kanade.tachiyomi.data.watchparty.connection.syncplay.SyncplayRoom
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisode
import eu.kanade.tachiyomi.data.watchparty.episode.isSameAs
import eu.kanade.tachiyomi.data.watchparty.friends.Friend
import eu.kanade.tachiyomi.data.watchparty.friends.FriendKey
import eu.kanade.tachiyomi.data.watchparty.friends.Friends
import eu.kanade.tachiyomi.data.watchparty.friends.isMarkOfAny
import eu.kanade.tachiyomi.data.watchparty.friends.isPersonMarkOfAny
import eu.kanade.tachiyomi.data.watchparty.open.RoomListing
import eu.kanade.tachiyomi.data.watchparty.open.toGlimpse
import eu.kanade.tachiyomi.data.watchparty.open.toListing
import eu.kanade.tachiyomi.data.watchparty.room.BlockedPerson
import eu.kanade.tachiyomi.data.watchparty.room.Delivery
import eu.kanade.tachiyomi.data.watchparty.room.HostMessage
import eu.kanade.tachiyomi.data.watchparty.room.HostedRoom
import eu.kanade.tachiyomi.data.watchparty.room.NewPoll
import eu.kanade.tachiyomi.data.watchparty.room.Participant
import eu.kanade.tachiyomi.data.watchparty.room.ParticipantMessage
import eu.kanade.tachiyomi.data.watchparty.room.PlannedAnime
import eu.kanade.tachiyomi.data.watchparty.room.PlayerStatus
import eu.kanade.tachiyomi.data.watchparty.room.RemovalReason
import eu.kanade.tachiyomi.data.watchparty.room.RoomSettings
import eu.kanade.tachiyomi.data.watchparty.room.WatchPartyRoom
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import eu.kanade.tachiyomi.data.watchparty.room.withoutRepeated
import eu.kanade.tachiyomi.data.watchparty.sharing.ComputerVideo
import eu.kanade.tachiyomi.data.watchparty.sharing.HostVideo
import eu.kanade.tachiyomi.data.watchparty.sharing.PartyVideoServer
import eu.kanade.tachiyomi.data.watchparty.sharing.toAvailable
import eu.kanade.tachiyomi.data.watchparty.sync.HostClock
import eu.kanade.tachiyomi.data.watchparty.sync.REPORT_MARGIN_MILLIS
import eu.kanade.tachiyomi.data.watchparty.sync.SlowVideoHelp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.Closeable
import java.io.IOException
import java.util.UUID
import kotlin.math.abs
import kotlin.time.Duration.Companion.minutes

/** One stay in a room, as its host or as a participant. Used from the main thread. */
internal abstract class PartySession(
    protected val events: Events,
    private val friends: Friends,
) : Closeable {
    protected val selfId: String = UUID.randomUUID().toString()
    protected var state: WatchPartyState.InRoom? = null
        private set

    /** What has to be added to this device's clock to get the host's, null until it's known. */
    abstract val hostClockOffsetMillis: Long?

    abstract fun start()

    abstract fun send(message: ParticipantMessage)

    private val activityTracker = PartyActivityTracker()
    private var lastReport: Report? = null

    /**
     * Tells the others how the player is doing, only when they couldn't tell it from the last time.
     *
     * @param player null when there is nothing playing.
     * @param otherContent what is playing instead of what the room watches, null when it isn't told.
     */
    fun reportStatus(
        status: PlayerStatus,
        player: PlayerSnapshot?,
        sourceName: String?,
        isDownloaded: Boolean,
        otherContent: WatchedContent?,
    ) {
        val message =
            ParticipantMessage.ReportStatus(status, player?.positionMillis, sourceName, isDownloaded, otherContent)
        val report = Report(message, player?.speed ?: 1f, SystemClock.elapsedRealtime())
        if (lastReport?.foretells(report) == true) return
        lastReport = report
        send(message)
    }

    private class Report(val message: ParticipantMessage.ReportStatus, val speed: Float, val atMillis: Long) {
        private val positionMillis = message.positionMillis

        fun foretells(later: Report): Boolean {
            if (message.copy(positionMillis = null) != later.message.copy(positionMillis = null)) return false
            if (positionMillis == null || later.positionMillis == null) return positionMillis == later.positionMillis
            val elapsed = if (message.status == PlayerStatus.Playing) (later.atMillis - atMillis) * speed else 0f
            return abs(positionMillis + elapsed - later.positionMillis) < REPORT_MARGIN_MILLIS
        }
    }

    fun onFollowing(following: Following, isCasting: Boolean, slowVideoHelp: Set<SlowVideoHelp>) = change {
        it.copy(
            following = following,
            isCasting = isCasting,
            hostClockOffsetMillis = hostClockOffsetMillis,
            slowVideoHelp = slowVideoHelp,
        )
    }

    protected abstract fun giveFriendKey(participantId: String, key: String)

    /** Asks [participantId] to be friends, or accepts it. */
    fun askToBeFriends(participantId: String) {
        val received = state?.friendRequests?.received?.get(participantId)
        change { it.copy(friendRequests = it.friendRequests.ask(participantId)) }
        giveFriendKey(participantId, friends.ownKey())
        if (received != null) keepFriend(participantId, received)
    }

    fun refuseToBeFriends(participantId: String) =
        change { it.copy(friendRequests = it.friendRequests.refuse(participantId)) }

    /** They aren't told, and still have this user as a friend. */
    fun removeFriend(participantId: String) {
        val current = state ?: return
        val mark = current.others.find { it.id == participantId }?.personMark ?: return
        friends.all()
            .filter { listOf(it).isPersonMarkOfAny(mark, current.room.id, participantId) }
            .forEach(friends::remove)
        change {
            it.copy(
                knownFriends = it.knownFriends - participantId,
                friendRequests = it.friendRequests.forget(participantId),
            )
        }
    }

    protected fun onFriendKey(participantId: String, key: String) {
        val requests = state?.friendRequests ?: return
        val changed = requests.receive(participantId, key)
        change { it.copy(friendRequests = changed) }
        if (participantId in changed.accepted && participantId !in requests.accepted) keepFriend(participantId, key)
    }

    private fun keepFriend(participantId: String, key: String) {
        val name = state?.room?.nameOf(participantId).orEmpty()
        if (name.isNotEmpty()) friends.add(Friend(key, name))
    }

    private fun WatchPartyState.InRoom.marks() = others.map { it.id to it.personMark }

    /** Those this user was already friends with before meeting them in this room. */
    private fun WatchPartyState.InRoom.withFriends(): WatchPartyState.InRoom {
        val all = friends.all()
        val known = others.filter { it.personMark?.let { mark -> all.isPersonMarkOfAny(mark, room.id, it.id) } == true }
        return copy(knownFriends = known.mapTo(mutableSetOf(), Participant::id))
    }

    fun onEpisode(episode: PartyEpisode) = change { it.copy(episode = episode) }

    fun onSaving(saving: SavingState) = change { it.copy(saving = saving) }

    protected fun enter(entered: WatchPartyState.InRoom) {
        val known = entered.withFriends()
        state = known
        lastReport = null
        events.onState(known)
    }

    protected fun change(change: (WatchPartyState.InRoom) -> WatchPartyState.InRoom) {
        val current = state ?: return
        val changed = change(current).let { if (it.marks() == current.marks()) it else it.withFriends() }
        if (changed == current) return
        state = changed
        events.onState(changed)
        onChanged(changed)
        if (changed.room != current.room) activityTracker.compare(current.room, changed.room).forEach(::onActivity)
    }

    protected open fun onChanged(state: WatchPartyState.InRoom) = Unit

    fun onActivity(activity: PartyActivity) {
        val line = ActivityLine(activity, System.currentTimeMillis())
        change {
            val previous = it.feed.lastOrNull() as? ActivityLine
            val replacesPrevious = previous != null &&
                line.atMillis - previous.atMillis < REPLACEABLE_MILLIS &&
                activity.replaces(previous.activity)
            it.withLine(line, if (replacesPrevious) it.feed.dropLast(1) else it.feed)
        }
        if (state?.selfName != activity.name) events.onFeedLine(line)
    }

    private fun WatchPartyState.InRoom.withLine(line: FeedLine, previous: List<FeedLine> = feed) =
        copy(feed = (previous + line).takeLast(MAX_FEED_LINES))

    /** Connections may still tell that they ended after this, which must not bring the room back. */
    override fun close() {
        state = null
    }

    protected fun onChat(chat: HostMessage.Chat) {
        val room = state?.room ?: return
        val line = ChatLine(
            participantId = chat.participantId,
            participantName = room.nameOf(chat.participantId),
            text = chat.text,
            isOwn = chat.participantId == selfId,
            atMillis = System.currentTimeMillis(),
        )
        change { it.withLine(line) }
        if (!line.isOwn) events.onFeedLine(line)
    }

    protected fun onReaction(reaction: HostMessage.Reaction) {
        val room = state?.room ?: return
        events.onReaction(PartyReaction(room.nameOf(reaction.participantId), reaction.emoji))
    }

    private fun WatchPartyRoom.nameOf(id: String) = participants.find { it.id == id }?.name.orEmpty()

    interface Events {
        fun onState(state: WatchPartyState)
        fun onReaction(reaction: PartyReaction)
        fun onFeedLine(line: FeedLine)
    }

    private companion object {
        const val MAX_FEED_LINES = 200
        const val REPLACEABLE_MILLIS = 15_000L
    }
}

/** Those the user keeps out of all their rooms. */
interface BlockedPeople {
    fun contains(deviceId: String): Boolean
    fun add(person: BlockedPerson)
}

/** What the host of a room can do besides what everyone can. */
interface HostActions {
    fun answerJoinRequest(participantId: String, accept: Boolean)
    fun expel(participantId: String)

    /** Lets someone who was refused or expelled come back, without asking again. */
    fun letBackIn(deviceId: String)

    /** Also keeps them out of the next rooms. */
    fun block(participantId: String)
    fun mute(participantId: String, isMuted: Boolean)
    fun changeSettings(settings: RoomSettings)

    /** Makes another invitation. The ones made until now stop working. */
    fun renewInvitation()

    /** Shows the room to the devices of the same network, or hides it. */
    fun setDiscoverable(isDiscoverable: Boolean)

    /**
     * Changes through where people of other networks come in, while the room goes on.
     *
     * @param servers null to only let in those of the same network.
     */
    fun setServers(servers: List<PartyServer>?)

    /** Lets anyone find the room in the servers it uses, or hides it. */
    fun setListed(isListed: Boolean)
    fun startPoll(poll: NewPoll)
    fun closePoll()

    /** Takes the poll that ended out of the room. */
    fun removePoll()

    /** Tells what comes next, before there is an episode. Null to leave the room as it was at the beginning. */
    fun plan(anime: PlannedAnime?)

    /** Accepting lets [participantId] watch from this device until the room ends. */
    fun answerVideoRequest(participantId: String, accept: Boolean)
}

internal class HostSession(
    private val scope: CoroutineScope,
    events: Events,
    private val lanRooms: LanRooms,
    private val address: String?,
    private val startsWithServers: List<PartyServer>?,
    private val context: Context,
    name: String,
    userName: String,
    private val password: String,
    private val startsDiscoverable: Boolean,
    startsListed: Boolean,
    private val blocked: BlockedPeople,
    private val friends: Friends,
    settings: RoomSettings,
    private val videoServer: PartyVideoServer,
    private val sharesVideo: () -> Boolean,
) : PartySession(events, friends), HostActions {
    private val keys = RoomKeys.generate()
    private val friendMark = FriendKey.mark(friends.ownKey(), keys.roomId)
    private val hosted =
        HostedRoom(
            roomId = keys.roomId,
            name = name,
            hostId = selfId,
            hostName = userName,
            settings = settings,
            hostPersonMark = FriendKey.personMark(friends.ownKey(), keys.roomId, selfId),
            isBlocked = blocked::contains,
            isFriend = { mark -> friends.all().isMarkOfAny(mark, keys.roomId) },
            isOpenToAnyone = { state?.isDiscoverable == true || state?.isListed == true },
            now = SystemClock::elapsedRealtime,
        )
    private val absences = mutableMapOf<String, Job>()
    private var server: RoomServer? = null
    private var announcement: Closeable? = null
    private var doors: OnlineDoors? = null
    private var isListed = startsListed
    private var syncplay: SyncplayRoom? = null
    private var listing: RoomListing? = null
    private var startJob: Job? = null
    private var pollJob: Job? = null
    private var renewalJob: Job? = null
    private var sharingJob: Job? = null
    private var servedVideo: PlayedVideo? = null
    private val computerVideo = ComputerVideo(context)

    override val hostClockOffsetMillis = 0L

    override fun start() {
        enter(WatchPartyState.InRoom(hosted.room, selfId, servers = startsWithServers))
        startJob = scope.launch {
            val accessKey = withContext(Dispatchers.Default) { SecureChannel.accessKey(password, keys.roomId) }
            val started = RoomServer(
                keys,
                accessKey,
                onMessage = { id, message -> scope.launch { onMessage(id, message) } },
                onDisconnected = { id -> scope.launch { onDisconnected(id) } },
                onArrived = { id, way -> scope.launch { change { it.copy(waysIn = it.waysIn + (id to way)) } } },
                onLook = { askRoom { state?.toGlimpse(friendMark) } },
                isTaken = { join ->
                    SyncplayRoom.isFromSyncplay(join.participantId) || askRoom { hosted.isTaken(join) }
                },
                mayRejoin = { join -> askRoom { hosted.mayRejoin(join) } },
                mayWatch = { request -> askRoom { hosted.mayWatch(request) } },
            )
            try {
                started.start()
            } catch (e: IOException) {
                logcat(LogPriority.WARN, e) { "The watch party can't be hosted" }
                events.onState(WatchPartyState.Ended(EndReason.NotHosted))
                return@launch
            }
            server = started
            val invitation =
                RoomInvitation(
                    keys.roomId,
                    hosted.room.name,
                    address?.let { LanAddress(it, started.port) },
                    needsPassword = password.isNotEmpty(),
                    ticket = hosted.ticket,
                )
            change { it.copy(invitation = invitation) }
            setDiscoverable(startsDiscoverable)
            renewInvitationInTime()
            openDoors(started)
        }
    }

    /** The invitation only says how to come from other networks while any way works. */
    private fun openDoors(server: RoomServer) {
        doors = OnlineDoors(
            context,
            keys,
            scope,
            serve = server::serve,
            openSyncplay = ::openToSyncplay,
            onReachable = { isReachable ->
                change {
                    val access = doors?.access
                    val invitation = it.invitation?.copy(online = access.takeIf { isReachable })
                    it.copy(isReachableOnline = isReachable.takeIf { access != null }, invitation = invitation)
                }
            },
        )
        setServers(state?.servers)
    }

    override fun setServers(servers: List<PartyServer>?) {
        change { it.copy(servers = servers) }
        val doors = doors ?: return
        doors.use(servers)
        deliver(hosted.useServers(servers.orEmpty().map(InvitationLink::textOf)))
        if (PartyServer.Syncplay !in servers.orEmpty()) syncplay = null
        showsListing(isListed)
    }

    private fun showsListing(isListed: Boolean) {
        change { it.copy(isListed = isListed.takeIf { doors?.canBeListed == true }) }
    }

    /** From the thread of a connection, as the room is only used from the one of [scope]. */
    private fun <T> askRoom(question: () -> T): T = runBlocking { scope.async { question() }.await() }

    override fun setListed(isListed: Boolean) {
        this.isListed = isListed
        showsListing(isListed)
    }

    override fun onChanged(state: WatchPartyState.InRoom) {
        val changed = state.toListing(needsPassword = password.isNotEmpty())?.copy(mark = friendMark)
        if (changed == listing) return
        listing = changed
        doors?.show(changed)
    }

    private fun openToSyncplay(place: SyncplayPlace, onReachable: (Boolean) -> Unit): Closeable =
        SyncplayRoom(
            place = place,
            hostName = state?.selfName.orEmpty(),
            ticket = { hosted.ticket },
            now = SystemClock::elapsedRealtime,
            onMessage = { id, message -> scope.launch { onMessage(id, message) } },
            onReachable = onReachable,
        ).also {
            syncplay = it
            it.start()
            it.onRoom(hosted.room)
        }

    private fun onMessage(participantId: String, message: ParticipantMessage) {
        if (message is ParticipantMessage.Join) absences.remove(participantId)?.cancel()
        val pollId = hosted.room.poll?.id
        deliver(hosted.onMessage(participantId, message))
        if (message is ParticipantMessage.Join) forgetWayOf(participantId)
        if (message is ParticipantMessage.StartPoll && hosted.room.poll?.id != pollId) endPollOnTime()
        if (message is ParticipantMessage.BeFriends && hosted.room.participants.any { it.id == participantId }) {
            onFriendKey(participantId, message.key)
        }
        if (message is ParticipantMessage.AskForVideo && !sharesVideo()) answerVideoRequest(participantId, false)
    }

    override fun giveFriendKey(participantId: String, key: String) =
        deliver(listOf(Delivery(participantId, HostMessage.BeFriends(key))))

    /** Of whoever wasn't let in or isn't here any more. */
    private fun forgetWayOf(participantId: String) {
        if (!hosted.knows(participantId)) change { it.copy(waysIn = it.waysIn - participantId) }
    }

    private fun onDisconnected(participantId: String) {
        if (state == null) return
        deliver(hosted.onDisconnected(participantId))
        forgetWayOf(participantId)
        if (hosted.room.participants.none { it.id == participantId && !it.isConnected }) return
        absences.remove(participantId)?.cancel()
        absences[participantId] = scope.launch {
            delay(MAX_ABSENCE_MILLIS)
            absences -= participantId
            deliver(hosted.remove(participantId))
            forgetWayOf(participantId)
        }
    }

    private fun deliver(deliveries: List<Delivery>) {
        deliveries.forEach { (participantId, message) ->
            server?.send(participantId, message)
            if (message is HostMessage.Chat) {
                // There a message is a single line.
                val line = message.copy(text = message.text.replace('\n', ' '))
                syncplay?.onChat(line, state?.others?.find { it.id == message.participantId }?.name)
            }
            if (participantId == null || participantId == selfId) {
                when (message) {
                    is HostMessage.Chat -> onChat(message)
                    is HostMessage.Reaction -> onReaction(message)
                    else -> Unit
                }
            }
        }
        syncplay?.onRoom(hosted.room)
        change {
            it.copy(
                room = hosted.room,
                joinRequests = hosted.joinRequests,
                refusedPeople = hosted.refusedPeople,
                videoRequests = hosted.videoRequests,
                invitation = it.invitation?.copy(ticket = hosted.ticket),
            )
        }
    }

    fun onPlayer(player: PlayerSnapshot, content: WatchedContent) {
        val previous = hosted.room.content
        if (content != previous) {
            if (previous?.isSameAs(content) == false) stopSharingVideo()
            deliver(hosted.watch(content, player.positionMillis))
            change { it.copy(ownVideo = null) }
        }
        // It goes on by itself, and the others would go back and forth for nothing.
        if (player.isChangingWindow && !player.isPlaying && hosted.room.playback?.isPlaying == true) return
        hostChange(hosted.room.playback, player, SystemClock.elapsedRealtime())?.let(::send)
    }

    /** The next one takes a while to load, and until then the last one would be given under its name. */
    private fun stopSharingVideo() {
        sharingJob?.cancel()
        servedVideo = null
        deliver(hosted.shareVideo(null))
    }

    /**
     * Prepares what the host plays for those who watch from its device.
     *
     * @param played null when there is nothing to share.
     */
    fun onVideo(played: PlayedVideo?) {
        if (played != null && played != state?.ownVideo) change { it.copy(ownVideo = played) }
        val wanted = played?.takeIf { hosted.hasVideoViewers }
        if (wanted == servedVideo) return
        stopSharingVideo()
        servedVideo = wanted
        if (wanted == null) return
        sharingJob = scope.launch {
            val shared = withContext(Dispatchers.IO) { videoServer.share(wanted.video, wanted.source) }
            deliver(hosted.shareVideo(shared))
        }
    }

    /** @return where a computer of this network can open the video of the room, null when it can't. */
    suspend fun linkForComputer(): String? {
        val played = state?.ownVideo ?: return null
        return withContext(Dispatchers.IO) { computerVideo.linkTo(played) }
    }

    /** Everyone waits where the host stopped watching. */
    fun onPlayerGone() {
        val playback = hosted.room.playback?.takeIf { it.isPlaying } ?: return
        deliver(hosted.control(playback.positionAt(SystemClock.elapsedRealtime()), isPlaying = false, playback.speed))
    }

    override fun send(message: ParticipantMessage) = deliver(hosted.onMessage(selfId, message))

    override fun letBackIn(deviceId: String) {
        hosted.letBackIn(deviceId)
        deliver(emptyList())
    }

    override fun answerJoinRequest(participantId: String, accept: Boolean) =
        deliver(hosted.answerJoinRequest(participantId, accept))

    override fun expel(participantId: String) = deliver(hosted.expel(participantId))

    override fun block(participantId: String) {
        hosted.personToBlock(participantId)?.let(blocked::add)
        expel(participantId)
    }

    override fun mute(participantId: String, isMuted: Boolean) = deliver(hosted.mute(participantId, isMuted))

    override fun changeSettings(settings: RoomSettings) {
        val minutesBefore = hosted.room.settings.invitationMinutes
        deliver(hosted.changeSettings(settings))
        if (settings.invitationMinutes != minutesBefore) renewInvitationInTime()
    }

    override fun renewInvitation() {
        hosted.renewTicket()
        change { it.copy(invitation = it.invitation?.copy(ticket = hosted.ticket)) }
        renewInvitationInTime()
    }

    /** The host always shows one that works, and the copies of the last one don't. */
    private fun renewInvitationInTime() {
        renewalJob?.cancel()
        val minutes = hosted.room.settings.invitationMinutes ?: return
        renewalJob = scope.launch {
            delay(minutes.minutes)
            renewInvitation()
        }
    }

    override fun setDiscoverable(isDiscoverable: Boolean) {
        val invitation = state?.invitation ?: return
        val port = invitation.lan?.port ?: return
        announcement?.close()
        announcement = if (isDiscoverable) lanRooms.announce(invitation, port) else null
        change { it.copy(isDiscoverable = isDiscoverable) }
    }

    override fun startPoll(poll: NewPoll) {
        deliver(hosted.startPoll(poll))
        endPollOnTime()
    }

    private fun endPollOnTime() {
        pollJob?.cancel()
        val endsAt = hosted.room.poll?.endsAtHostMillis ?: return
        pollJob = scope.launch {
            delay(endsAt - SystemClock.elapsedRealtime())
            closePoll()
        }
    }

    override fun closePoll() = deliver(hosted.closePoll())

    override fun removePoll() = deliver(hosted.removePoll())

    override fun plan(anime: PlannedAnime?) {
        stopSharingVideo()
        deliver(hosted.plan(anime))
        change { it.copy(ownVideo = null) }
    }

    override fun answerVideoRequest(participantId: String, accept: Boolean) =
        deliver(hosted.answerVideoRequest(participantId, accept))

    override fun close() {
        super.close()
        startJob?.cancel()
        pollJob?.cancel()
        renewalJob?.cancel()
        sharingJob?.cancel()
        absences.values.forEach(Job::cancel)
        scope.launch(Dispatchers.IO) {
            videoServer.stop()
            computerVideo.close()
        }
        announcement?.close()
        doors?.close()
        server?.send(null, HostMessage.Removed(RemovalReason.RoomClosed))
        server?.close()
    }
}

/** How long to keep trying to enter for the first time after it fails, as a network may drop for a moment. */
private const val MAX_ENTERING_MILLIS = 15_000L

/** The same for whoever was already waiting to be let in. */
private const val MAX_WAITING_MILLIS = 60_000L

/** How long a place is kept for whoever lost the connection. Some phones take most of a minute to get their Wi-Fi back. */
private const val MAX_ABSENCE_MILLIS = 120_000L

internal class ParticipantSession(
    private val scope: CoroutineScope,
    events: Events,
    private val friends: Friends,
    invitation: RoomInvitation,
    private val userName: () -> String,
    private val deviceId: String,
    private val password: String,
    private val context: Context,
) : PartySession(events, friends) {
    private val clock = HostClock()
    private val sending = Dispatchers.IO.limitedParallelism(1)

    /** How to come back, with what the host has said of the room since entering. */
    @Volatile
    var invitation = invitation
        private set

    @Volatile
    private var client: RoomLink? = null

    @Volatile
    private var rejoinToken: String? = null

    @Volatile
    private var isLeaving = false

    @Volatile
    private var hasAsked = false
    private var tunnel: VideoTunnel? = null
    private var canGetVideo = false
    private var job: Job? = null

    override val hostClockOffsetMillis: Long? get() = clock.offsetMillis

    override fun start() {
        job = scope.launch {
            val accessKey =
                withContext(Dispatchers.Default) { SecureChannel.accessKey(password, invitation.roomId) }
            val connector = RoomConnector(context, accessKey, userName)
            val reason = NetworkChanges(context, onMoved = { client?.takeUnless { isLeaving }?.close() }).use {
                stayUntilTheEnd(connector, accessKey, it)
            }
            events.onState(WatchPartyState.Ended(reason, invitation.takeIf { reason == EndReason.WrongPassword }))
        }
    }

    /** Comes back as many times as needed. Returns why it can't any more. */
    private suspend fun stayUntilTheEnd(
        connector: RoomConnector,
        accessKey: ByteArray,
        changes: NetworkChanges,
    ): EndReason {
        var failedAttempts = 0
        var lostAtMillis: Long? = null
        while (true) {
            val reason = try {
                stay(connector, accessKey) {
                    failedAttempts = 0
                    lostAtMillis = null
                }
            } catch (e: WrongPasswordException) {
                logcat(LogPriority.DEBUG, e)
                EndReason.WrongPassword
            } catch (e: WrongHostException) {
                logcat(LogPriority.DEBUG, e)
                EndReason.WrongHost
            } catch (e: IOException) {
                logcat(LogPriority.DEBUG, e) { "The connection to the watch party was lost" }
                val now = SystemClock.elapsedRealtime()
                val lostAt = lostAtMillis ?: now.also { lostAtMillis = it }
                val wait = RETRY_MILLIS.getOrElse(failedAttempts++) { RETRY_MILLIS.last() }
                val patience = when {
                    rejoinToken != null -> MAX_ABSENCE_MILLIS

                    hasAsked -> MAX_WAITING_MILLIS

                    // Trying again wouldn't change what the networks allow.
                    e is NoDirectConnectionException -> 0

                    else -> MAX_ENTERING_MILLIS
                }
                when {
                    now - lostAt < patience -> null.also { delayRetry(changes, wait) }
                    rejoinToken != null -> EndReason.LostConnection
                    e is NoDirectConnectionException -> EndReason.NoDirectConnection
                    invitation.isOnlyNearby -> EndReason.OnlyNearby
                    else -> EndReason.NoConnection
                }
            }
            if (reason != null) return reason
        }
    }

    private suspend fun delayRetry(changes: NetworkChanges, millis: Long) {
        change { it.copy(isReconnecting = true) }
        changes.waitUpTo(millis)
    }

    /** Stays connected until the host ends it. */
    private suspend fun stay(connector: RoomConnector, accessKey: ByteArray, onJoined: () -> Unit): EndReason {
        var opened: RoomLink? = null
        var pings: Job? = null
        try {
            // Connecting can't be interrupted, and leaving meanwhile discards what this returns.
            val connected = withContext(Dispatchers.IO) {
                connector.connect(invitation).also { opened = it }
            }
            // The host expects this message before any other.
            withContext(sending) {
                connected.send(
                    ParticipantMessage.Join(
                        participantId = selfId,
                        rejoinToken = rejoinToken,
                        name = userName(),
                        ticket = invitation.ticket,
                        deviceId = deviceId,
                        friendMark = FriendKey.mark(friends.ownKey(), invitation.roomId),
                        personMark = FriendKey.personMark(friends.ownKey(), invitation.roomId, selfId),
                    ),
                )
            }
            client = connected
            openTunnel(connected, accessKey)
            pings = scope.launch {
                var sent = 0
                while (isActive) {
                    send(ParticipantMessage.Ping(SystemClock.elapsedRealtime()))
                    sent++
                    val isOften = connected.isDirect || sent < PINGS_TO_KNOW_CLOCK
                    delay(if (isOften) PING_INTERVAL_MILLIS else RELAYED_PING_INTERVAL_MILLIS)
                }
            }
            while (true) {
                val message = runInterruptible(Dispatchers.IO) { connected.receive() }
                if (message is HostMessage.Welcome || message is HostMessage.WaitingForApproval) onJoined()
                if (message is HostMessage.Removed) return message.reason.toEndReason()
                onMessage(message)
            }
        } finally {
            pings?.cancel()
            // Leaving closes the one in use itself, once the host has been told.
            opened?.takeUnless { isLeaving && it === client }?.let { unused ->
                // It may still have to write or wait, which can't be done in the main thread.
                withContext(NonCancellable + Dispatchers.IO) { runCatching { unused.close() } }
            }
        }
    }

    private fun onMessage(message: HostMessage) {
        when (message) {
            is HostMessage.Welcome -> {
                rejoinToken = message.rejoinToken
                val room = message.room.withoutRepeated()
                onServers(room)
                enter(
                    state?.withRoom(room)?.copy(isReconnecting = false)
                        ?: WatchPartyState.InRoom(
                            room,
                            selfId,
                            invitation = room.invitationToShare(),
                            canGetVideo = canGetVideo,
                        ),
                )
                // It may have changed while this device was away.
                val hostVideo = state?.hostVideo
                if (hostVideo is HostVideo.Waiting || hostVideo is HostVideo.Available) {
                    send(ParticipantMessage.AskForVideo)
                }
            }

            is HostMessage.WaitingForApproval -> {
                hasAsked = true
                events.onState(WatchPartyState.Joining(invitation.name, isWaitingForApproval = true))
            }

            is HostMessage.RoomChanged -> {
                onServers(message.room)
                change { it.withRoom(message.room.withoutRepeated()) }
            }

            is HostMessage.SharedVideo -> change {
                // It was on its way when this user stopped asking.
                if (it.hostVideo is HostVideo.NotAsked) return@change it
                val title = it.room.content?.let { content -> "${content.title} · ${content.episodeName}" }.orEmpty()
                it.copy(hostVideo = available(message, title) ?: HostVideo.Refused)
            }

            is HostMessage.VideoRefused -> change {
                if (it.hostVideo is HostVideo.NotAsked) it else it.copy(hostVideo = HostVideo.Refused)
            }

            is HostMessage.BeFriends -> state?.room?.hostId?.let { onFriendKey(it, message.key) }

            is HostMessage.Chat -> onChat(message)

            is HostMessage.Reaction -> onReaction(message)

            is HostMessage.Pong ->
                clock.onPong(message.sentAtMillis, message.hostMillis, SystemClock.elapsedRealtime())

            is HostMessage.StillThere -> send(ParticipantMessage.Ping(SystemClock.elapsedRealtime()))

            is HostMessage.Removed, is HostMessage.Glimpse, is HostMessage.Unknown -> Unit
        }
    }

    private fun onServers(room: WatchPartyRoom) {
        invitation = invitation.knowing(InvitationLink.serversOf(room.servers))
    }

    /** Without what let this user in, so the host still decides about the others. Null when they can't invite. */
    private fun WatchPartyRoom.invitationToShare(): RoomInvitation? =
        invitation.copy(name = name, ticket = null).takeIf { settings.participantsCanInvite }

    /** The video of the host is only good for the episode it was given for. */
    private fun WatchPartyState.InRoom.withRoom(changed: WatchPartyRoom): WatchPartyState.InRoom {
        val isSameEpisode = changed.content?.let { room.content?.isSameAs(it) } == true
        val isOutdated = !isSameEpisode && hostVideo is HostVideo.Available
        return copy(
            room = changed,
            invitation = changed.invitationToShare(),
            hostVideo = if (isOutdated) HostVideo.Waiting(opensWhenReady = false) else hostVideo,
        )
    }

    private fun openTunnel(connected: RoomLink, accessKey: ByteArray) {
        canGetVideo = connected.openStream != null
        change { it.copy(canGetVideo = canGetVideo) }
        if (tunnel != null) return
        tunnel = VideoTunnel(
            openStream = { client?.openStream?.invoke() ?: throw IOException("The host can't be reached directly") },
            roomId = invitation.roomId,
            accessKey = accessKey,
            participantId = selfId,
            rejoinToken = { rejoinToken },
        )
    }

    private fun available(video: HostMessage.SharedVideo, title: String): HostVideo.Available? = try {
        val opened = tunnel ?: return null
        video.toAvailable(title)?.also { video.ports.forEach(opened::open) }
    } catch (e: IOException) {
        logcat(LogPriority.WARN, e) { "The video of the host can't be brought" }
        null
    }

    /** Participants only talk to the host. */
    override fun giveFriendKey(participantId: String, key: String) = send(ParticipantMessage.BeFriends(key))

    fun askForVideo() {
        change { it.copy(hostVideo = HostVideo.Waiting(opensWhenReady = true)) }
        send(ParticipantMessage.AskForVideo)
    }

    fun stopAskingForVideo() {
        change { it.copy(hostVideo = HostVideo.NotAsked) }
        send(ParticipantMessage.StopAskingForVideo)
    }

    override fun send(message: ParticipantMessage) {
        val connected = client ?: return
        scope.launch(sending) {
            try {
                connected.send(message)
            } catch (e: IOException) {
                logcat(LogPriority.DEBUG, e) { "The message didn't reach the watch party" }
            }
        }
    }

    override fun close() {
        super.close()
        isLeaving = client != null
        job?.cancel()
        tunnel?.close()
        val connected = client ?: return
        scope.launch(sending) {
            runCatching { connected.send(ParticipantMessage.Leave) }
            connected.close()
        }
    }

    private fun RemovalReason.toEndReason() = when (this) {
        RemovalReason.Refused -> EndReason.Refused
        RemovalReason.RoomFull -> EndReason.RoomFull
        RemovalReason.RoomLocked -> EndReason.RoomLocked
        RemovalReason.Expelled -> EndReason.Expelled
        RemovalReason.RoomClosed -> EndReason.RoomClosed
    }

    private companion object {
        const val PING_INTERVAL_MILLIS = 3_000L
        const val RELAYED_PING_INTERVAL_MILLIS = 60_000L
        const val PINGS_TO_KNOW_CLOCK = 5
        val RETRY_MILLIS = listOf(1_000L, 2_000L, 4_000L, 8_000L)
    }
}
