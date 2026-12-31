package eu.kanade.tachiyomi.data.watchparty.room

import eu.kanade.tachiyomi.data.watchparty.episode.isSameAs
import java.security.MessageDigest
import java.security.SecureRandom

/** A message of the host for [participantId], or for everyone in the room when it's null. */
data class Delivery(val participantId: String?, val message: HostMessage)

/**
 * The rules of a room, which only its host applies: who is in, what each one may do, and the state they all see.
 *
 * It doesn't know about connections. It isn't thread safe, everything has to be called from the same thread.
 *
 * @param hostPersonMark tells the friends of the host who it is.
 * @param isBlocked whether the host keeps out that device.
 * @param isFriend whether that mark is the one of a friend of the host in this room.
 * @param isOpenToAnyone whether people find the room by themselves, so they come without an invitation.
 * @param now the clock of the host, in milliseconds.
 */
class HostedRoom(
    roomId: String,
    name: String,
    private val hostId: String,
    hostName: String,
    settings: RoomSettings,
    hostPersonMark: String? = null,
    private val isBlocked: (deviceId: String) -> Boolean = { false },
    private val isFriend: (mark: String) -> Boolean = { false },
    private val isOpenToAnyone: () -> Boolean = { true },
    private val now: () -> Long,
) {
    var room = WatchPartyRoom(
        id = roomId,
        name = name.cleaned(MAX_NAME_LENGTH),
        hostId = hostId,
        settings = settings,
        participants = listOf(Participant(hostId, hostName.cleaned(MAX_NAME_LENGTH), personMark = hostPersonMark)),
    )
        private set

    /** Those who asked to join, with their names by id. */
    var joinRequests = emptyMap<String, String>()
        private set

    /** Whoever brings it was invited by the host, so there is no need to ask. */
    var ticket = newToken(TICKET_BYTES)
        private set

    /** Those who asked to watch from the device of the host. */
    var videoRequests = emptySet<String>()
        private set

    /** Those the host lets watch from its device, also the episodes to come. */
    private val videoViewers = mutableSetOf<String>()
    private var sharedVideo: HostMessage.SharedVideo? = null

    val hasVideoViewers: Boolean get() = videoViewers.isNotEmpty()

    private val rejoinTokens = mutableMapOf<String, String>()

    /** Those let in who haven't said anything since, so they may not know it yet. */
    private val unaware = mutableSetOf<String>()
    private val expelled = mutableSetOf<String>()

    /** Only the host knows them. */
    private val deviceIds = mutableMapOf<String, String>()

    /** Of those waiting for the host, by their id. */
    private val personMarks = mutableMapOf<String, String>()

    /** Those who were told no, and would otherwise only have to ask again. */
    private val refusedDevices = mutableMapOf<String, String>()

    /** Those the host let come back after that. */
    private val allowedDevices = mutableSetOf<String>()

    /** The names of those who need the host to come back, by the id of their device. The blocked ones aren't here. */
    val refusedPeople: Map<String, String> get() = refusedDevices.filterKeys { !isBlocked(it) }
    private val limits = mutableMapOf<String, RateLimit>()

    /** Apart from [limits], as players tell how they go by themselves and that can't use up the chat of anyone. */
    private val reportLimits = mutableMapOf<String, RateLimit>()

    /** The devices of those the host muted, who could otherwise leave and enter again to write. */
    private val mutedDevices = mutableSetOf<String>()

    /** Those who left, for the host to still be able to block them. */
    private val gone = mutableMapOf<String, BlockedPerson>()

    /** Goes on after the video is taken out, so nobody takes the next one for the same. */
    private var playbackSequence = 0L

    /** Those whose last try to enter was refused, maybe with the id of someone who is in the room. */
    private val turnedAway = mutableSetOf<String>()

    /** Handles what [participantId] sent. The id is the one of the connection, never one taken from the message. */
    fun onMessage(participantId: String, message: ParticipantMessage): List<Delivery> {
        if (message is ParticipantMessage.Join) {
            return onJoin(participantId, message).also { deliveries ->
                if (deliveries.any { it.participantId == participantId && it.message is HostMessage.Removed }) {
                    turnedAway += participantId
                } else {
                    turnedAway -= participantId
                }
            }
        }
        // Those waiting to be accepted ping too, or their connection would look lost.
        if (message is ParticipantMessage.Ping && participantId in joinRequests) return pong(participantId, message)
        val participant = participant(participantId) ?: return emptyList()
        unaware -= participantId
        return when (message) {
            // It also ends the connection, or whoever keeps it open would go on receiving everything unseen.
            is ParticipantMessage.Leave -> refuse(participantId, RemovalReason.Refused) + remove(participantId)

            is ParticipantMessage.Rename -> onRename(participant, message.name)

            is ParticipantMessage.Chat -> onChat(participant, message.text)

            is ParticipantMessage.React -> onReaction(participant, message.emoji)

            is ParticipantMessage.Vote -> onVote(participant, message)

            is ParticipantMessage.StartPoll -> onStartPoll(participant, message.poll)

            is ParticipantMessage.ClosePoll -> onClosePoll(participant, message.pollId)

            is ParticipantMessage.ControlPlayback -> onControl(participant, message)

            is ParticipantMessage.ReportStatus -> onReport(participantId, message)

            is ParticipantMessage.AskForVideo -> onVideoRequest(participantId)

            is ParticipantMessage.StopAskingForVideo -> {
                videoRequests = videoRequests - participantId
                videoViewers -= participantId
                emptyList()
            }

            is ParticipantMessage.Ping -> pong(participantId, message)

            // The host answers it itself.
            is ParticipantMessage.BeFriends -> emptyList()

            is ParticipantMessage.Join, is ParticipantMessage.OpenVideo, is ParticipantMessage.Look,
            is ParticipantMessage.Unknown,
            -> emptyList()
        }
    }

    private fun onReport(participantId: String, report: ParticipantMessage.ReportStatus): List<Delivery> {
        if (!isWithinReportLimit(participantId)) return emptyList()
        return update(participantId) {
            it.copy(
                status = report.status,
                positionMillis = report.positionMillis?.coerceAtLeast(0),
                atHostMillis = now(),
                sourceName = report.sourceName?.cleaned(MAX_NAME_LENGTH),
                isDownloaded = report.isDownloaded,
                otherContent = report.otherContent?.cleaned(),
            )
        }
    }

    private fun pong(participantId: String, ping: ParticipantMessage.Ping) =
        listOf(Delivery(participantId, HostMessage.Pong(ping.sentAtMillis, now())))

    private fun onJoin(participantId: String, join: ParticipantMessage.Join): List<Delivery> {
        val name = join.name.cleaned(MAX_NAME_LENGTH).ifEmpty { return refuse(participantId, RemovalReason.Refused) }
        val known = participant(participantId)
        val deviceId = join.deviceId?.take(MAX_ID_LENGTH)
        val personMark = join.personMark?.take(MAX_ID_LENGTH)
        val hasTicket = isSecretEqual(ticket, join.ticket)
        return when {
            participantId.length > MAX_PARTICIPANT_ID_LENGTH -> refuse(participantId, RemovalReason.Refused)

            participantId == hostId || participantId in expelled || (deviceId != null && isBlocked(deviceId)) ->
                refuse(participantId, RemovalReason.Refused)

            known != null ->
                if (mayRejoin(join)) {
                    admit(known.copy(name = name, isConnected = true))
                } else {
                    refuse(participantId, RemovalReason.Refused)
                }

            deviceId in refusedDevices && !hasTicket -> refuse(participantId, RemovalReason.Refused)

            room.settings.isLocked -> refuse(participantId, RemovalReason.RoomLocked)

            isFullFor(deviceId) -> refuse(participantId, RemovalReason.RoomFull)

            !hasTicket && deviceId !in allowedDevices && !mayFriendEnter(join) && needsApproval(join) -> {
                if (participantId !in joinRequests && joinRequests.size >= MAX_JOIN_REQUESTS) {
                    return refuse(participantId, RemovalReason.RoomFull)
                }
                joinRequests = joinRequests + (participantId to name)
                remember(participantId, deviceId)
                personMark?.let { personMarks[participantId] = it }
                listOf(Delivery(participantId, HostMessage.WaitingForApproval))
            }

            else -> {
                remember(participantId, deviceId)
                admit(Participant(participantId, name, personMark = personMark))
            }
        }
    }

    /** An invitation that no longer works isn't one, also in the rooms that don't ask. */
    private fun needsApproval(join: ParticipantMessage.Join) =
        room.settings.approveJoins || join.ticket != null || !isOpenToAnyone()

    private fun mayFriendEnter(join: ParticipantMessage.Join) =
        room.settings.letFriendsIn && join.friendMark?.let(isFriend) == true

    private fun remember(participantId: String, deviceId: String?) {
        if (deviceId != null) deviceIds[participantId] = deviceId
    }

    /** What to keep to not let [participantId] in again, null when its device can't be told apart. */
    fun personToBlock(participantId: String): BlockedPerson? {
        val deviceId = deviceIds[participantId] ?: return gone[participantId]
        return BlockedPerson(deviceId, participant(participantId)?.name ?: joinRequests[participantId] ?: return null)
    }

    private fun onVideoRequest(participantId: String): List<Delivery> {
        if (participantId == hostId) return emptyList()
        if (participantId in videoViewers) return listOfNotNull(sharedVideo?.let { Delivery(participantId, it) })
        if (isWithinLimit(participantId)) videoRequests = videoRequests + participantId
        return emptyList()
    }

    fun answerVideoRequest(participantId: String, accept: Boolean): List<Delivery> {
        if (participantId !in videoRequests) return emptyList()
        videoRequests = videoRequests - participantId
        if (!accept) return listOf(Delivery(participantId, HostMessage.VideoRefused))
        videoViewers += participantId
        return listOfNotNull(sharedVideo?.let { Delivery(participantId, it) })
    }

    /** Whether whoever sends [join] has to be sent away, as the id it uses is the one of somebody else. */
    fun isTaken(join: ParticipantMessage.Join): Boolean {
        val id = join.participantId
        return id == hostId || id.length > MAX_PARTICIPANT_ID_LENGTH || (participant(id) != null && !mayRejoin(join))
    }

    /** Whether [participantId] is in the room or waiting to be. */
    fun knows(participantId: String) = participantId in joinRequests || participant(participantId) != null

    /** Whether [join] comes from the same device as before. */
    fun mayRejoin(join: ParticipantMessage.Join): Boolean {
        val id = join.participantId
        if (isRejoinToken(id, join.rejoinToken)) return true
        // Whoever lost the connection before being let in has no token yet, and only hosts know the id of a device.
        val isEntering = id in joinRequests || id in unaware
        return isEntering && join.deviceId != null && deviceIds[id] == join.deviceId.take(MAX_ID_LENGTH)
    }

    /** Whether [request] comes from someone the host lets, and only for what it's sharing. */
    fun mayWatch(request: ParticipantMessage.OpenVideo): Boolean {
        val video = sharedVideo ?: return false
        return request.participantId in videoViewers &&
            isRejoinToken(request.participantId, request.rejoinToken) &&
            request.port in video.ports
    }

    /** @param video null while there is nothing to share, like something private. */
    fun shareVideo(video: HostMessage.SharedVideo?): List<Delivery> {
        if (video == sharedVideo) return emptyList()
        sharedVideo = video
        return if (video == null) emptyList() else videoViewers.map { Delivery(it, video) }
    }

    fun answerJoinRequest(participantId: String, accept: Boolean): List<Delivery> {
        val name = joinRequests[participantId] ?: return emptyList()
        joinRequests = joinRequests - participantId
        val personMark = personMarks.remove(participantId)
        return when {
            !accept -> {
                deviceIds.remove(participantId)?.let { refuseDevice(it, name) }
                refuse(participantId, RemovalReason.Refused)
            }

            isFullFor(deviceIds[participantId]) -> refuse(participantId, RemovalReason.RoomFull)

            else -> admit(Participant(participantId, name, personMark = personMark))
        }
    }

    private fun refuseDevice(deviceId: String, name: String) {
        refusedDevices[deviceId] = name
        allowedDevices -= deviceId
    }

    /** The host changed its mind about someone it refused or expelled. */
    fun letBackIn(deviceId: String) {
        if (refusedDevices.remove(deviceId) != null) allowedDevices += deviceId
    }

    private fun admit(participant: Participant): List<Delivery> {
        val previous = previousOf(participant.id)
        previous.forEach { remove(it.id) }
        if (participant.id !in rejoinTokens) unaware += participant.id
        val token = rejoinTokens.getOrPut(participant.id) { newToken() }
        val others = room.participants.filterNot { it.id == participant.id }
        // Coming in again doesn't give back what the host took.
        val isMuted = participant.isMuted || previous.any { it.isMuted } || deviceIds[participant.id] in mutedDevices
        val admitted = participant.copy(isMuted = isMuted)
        room = room.copy(participants = others + admitted)
        return previous.flatMap { refuse(it.id, RemovalReason.Refused) } +
            listOf(Delivery(participant.id, HostMessage.Welcome(token, room)), roomChanged())
    }

    /** An app that starts again comes with another id, and its device would be in the room twice. */
    private fun previousOf(participantId: String): List<Participant> {
        val deviceId = deviceIds[participantId] ?: return emptyList()
        return room.participants.filter { it.id != participantId && deviceIds[it.id] == deviceId }
    }

    private fun refuse(participantId: String, reason: RemovalReason) =
        listOf(Delivery(participantId, HostMessage.Removed(reason)))

    /** Keeps the place of [participantId], who may come back. */
    fun onDisconnected(participantId: String): List<Delivery> {
        if (turnedAway.remove(participantId)) return emptyList()
        joinRequests = joinRequests - participantId
        personMarks -= participantId
        if (participant(participantId) == null) deviceIds -= participantId
        return update(participantId) { it.copy(isConnected = false, status = null) }
    }

    /** The invitations made until now stop letting people in. Those who are in the room stay. */
    fun renewTicket() {
        ticket = newToken(TICKET_BYTES)
    }

    fun expel(participantId: String): List<Delivery> {
        if (participantId == hostId || participant(participantId) == null) return emptyList()
        expelled += participantId
        deviceIds[participantId]?.let { refuseDevice(it, participant(participantId)?.name.orEmpty()) }
        // The invitation they came with would let them in again.
        renewTicket()
        return refuse(participantId, RemovalReason.Expelled) + remove(participantId)
    }

    /** Frees the place of [participantId], who left or didn't come back. */
    fun remove(participantId: String): List<Delivery> {
        if (participantId == hostId || participant(participantId) == null) return emptyList()
        personToBlock(participantId)?.let { gone[participantId] = it }
        rejoinTokens -= participantId
        unaware -= participantId
        videoRequests = videoRequests - participantId
        videoViewers -= participantId
        limits -= participantId
        reportLimits -= participantId
        deviceIds -= participantId
        val poll = room.poll?.takeIf { !it.isClosed }?.let { it.copy(votes = it.votes - participantId) } ?: room.poll
        room = room.copy(participants = room.participants.filterNot { it.id == participantId })
        // Whoever was left to vote may be the one who isn't here any more.
        room = room.copy(poll = poll?.endedIfAllVoted())
        return listOf(roomChanged())
    }

    fun mute(participantId: String, isMuted: Boolean): List<Delivery> {
        deviceIds[participantId]?.let { if (isMuted) mutedDevices += it else mutedDevices -= it }
        return update(participantId) { it.copy(isMuted = isMuted) }
    }

    fun changeSettings(settings: RoomSettings): List<Delivery> {
        room = room.copy(settings = settings)
        return listOf(roomChanged())
    }

    /** @param servers those that let people in from other networks. */
    fun useServers(servers: List<String>): List<Delivery> {
        if (servers == room.servers) return emptyList()
        room = room.copy(servers = servers)
        return listOf(roomChanged())
    }

    /** Everyone starts [content] from [positionMillis], paused until the host plays it. */
    fun watch(content: WatchedContent, positionMillis: Long): List<Delivery> {
        val isSameEpisode = room.content?.isSameAs(content) == true
        room = room.copy(content = content, planned = null)
        // Only its details changed, like the duration once the video loads.
        if (isSameEpisode && room.playback != null) return listOf(roomChanged())
        return control(positionMillis, isPlaying = false, speed = 1f)
    }

    /** Leaves the room without a video, as it was at the beginning. */
    fun stopWatching(): List<Delivery> = plan(null)

    /** Tells what comes next instead of what the room was watching. */
    fun plan(anime: PlannedAnime?): List<Delivery> {
        if (room.content == null && room.planned == anime) return emptyList()
        room = room.copy(content = null, playback = null, planned = anime)
        return listOf(roomChanged())
    }

    fun control(positionMillis: Long, isPlaying: Boolean, speed: Float): List<Delivery> {
        val playback = PlaybackState(positionMillis.coerceAtLeast(0), isPlaying, speed, now(), ++playbackSequence)
        room = room.copy(playback = playback)
        return listOf(roomChanged())
    }

    private fun onControl(participant: Participant, message: ParticipantMessage.ControlPlayback): List<Delivery> {
        // It may have been sent before the host took the video out.
        val hasVideo = room.content != null
        if (participant.id != hostId || !hasVideo || message.speed !in SPEEDS) return emptyList()
        return control(message.positionMillis, message.isPlaying, message.speed)
    }

    private fun onRename(participant: Participant, newName: String): List<Delivery> {
        val cleaned = newName.cleaned(MAX_NAME_LENGTH)
        if (cleaned.isEmpty() || !isWithinLimit(participant.id)) return emptyList()
        return update(participant.id) { it.copy(name = cleaned) }
    }

    private fun onChat(participant: Participant, text: String): List<Delivery> {
        val cleaned = text.cleanedLines()
        if (cleaned.isEmpty() || !canChat(participant) || !isWithinLimit(participant.id)) return emptyList()
        return listOf(Delivery(null, HostMessage.Chat(participant.id, cleaned, now())))
    }

    private fun onReaction(participant: Participant, emoji: String): List<Delivery> {
        if (emoji !in REACTIONS || !canChat(participant) || !isWithinLimit(participant.id)) return emptyList()
        return listOf(Delivery(null, HostMessage.Reaction(participant.id, emoji)))
    }

    private fun canChat(participant: Participant): Boolean =
        participant.id == hostId || (room.settings.participantsCanChat && !participant.isMuted)

    private fun onStartPoll(participant: Participant, poll: NewPoll): List<Delivery> {
        val isAllowed = room.settings.participantsCanStartPolls && !participant.isMuted
        val isFree = room.poll?.isClosed != false
        if (!isAllowed || !isFree || !isWithinLimit(participant.id)) return emptyList()
        return startPoll(
            poll = poll.copy(durationMillis = poll.durationMillis?.coerceIn(POLL_DURATIONS)),
            authorId = participant.id,
        )
    }

    private fun onClosePoll(participant: Participant, pollId: String): List<Delivery> {
        val isOwn = room.poll?.let { it.id == pollId && it.authorId == participant.id } == true
        return if (isOwn) closePoll() else emptyList()
    }

    /** Replaces the previous poll. */
    fun startPoll(poll: NewPoll, authorId: String = hostId): List<Delivery> {
        val question = poll.question.cleaned(MAX_CHAT_LENGTH)
        val options = poll.options
            .map { it.copy(text = it.text.cleaned(MAX_POLL_OPTION_LENGTH), anime = it.anime?.cleaned()) }
            .filter { it.text.isNotEmpty() }
            .distinctBy(PollOption::text)
        if (question.isEmpty() || options.size !in 2..MAX_POLL_OPTIONS) return emptyList()
        room = room.copy(
            poll = Poll(
                id = newToken(),
                question = question,
                options = options,
                endsAtHostMillis = poll.durationMillis?.plus(now()),
                allowsSeveral = poll.allowsSeveral,
                allowsChanges = poll.allowsChanges,
                endsWhenAllVote = poll.endsWhenAllVote,
                authorId = authorId,
            ),
        )
        return listOf(roomChanged())
    }

    /** Takes a poll that ended out of the room. */
    fun removePoll(): List<Delivery> {
        if (room.poll?.isClosed != true) return emptyList()
        room = room.copy(poll = null)
        return listOf(roomChanged())
    }

    fun closePoll(): List<Delivery> {
        val poll = room.poll?.takeIf { !it.isClosed } ?: return emptyList()
        room = room.copy(poll = poll.copy(isClosed = true))
        return listOf(roomChanged())
    }

    private fun onVote(participant: Participant, vote: ParticipantMessage.Vote): List<Delivery> {
        val poll = room.poll ?: return emptyList()
        val isAllowed = participant.id == hostId || room.settings.participantsCanVote
        val isOpen = !poll.isClosed && (poll.endsAtHostMillis == null || now() < poll.endsAtHostMillis)
        if (!isAllowed || !isOpen || poll.id != vote.pollId || !poll.accepts(participant.id, vote.options)) {
            return emptyList()
        }
        if (!isWithinReportLimit(participant.id)) return emptyList()
        val others = poll.votes - participant.id
        val votes = if (vote.options.isEmpty()) others else others + (participant.id to vote.options)
        room = room.copy(poll = poll.copy(votes = votes).endedIfAllVoted())
        return listOf(roomChanged())
    }

    private fun Poll.endedIfAllVoted(): Poll {
        val voters = room.voters()
        // Alone in the room it would end with the first vote.
        val isDone = endsWhenAllVote && voters.size > 1 && voters.all { it.id in votes }
        return if (isDone) copy(isClosed = true) else this
    }

    private fun Poll.accepts(participantId: String, chosen: Set<Int>): Boolean {
        val canStillVote = allowsChanges || participantId !in votes
        val isRightAmount = if (allowsSeveral) chosen.size <= options.size else chosen.size <= 1
        return canStillVote && isRightAmount && options.indices.toList().containsAll(chosen)
    }

    private fun update(participantId: String, change: (Participant) -> Participant): List<Delivery> {
        val current = participant(participantId) ?: return emptyList()
        val changed = change(current)
        if (changed == current) return emptyList()
        room = room.copy(participants = room.participants.map { if (it.id == participantId) changed else it })
        return listOf(roomChanged())
    }

    private fun participant(id: String) = room.participants.find { it.id == id }

    /** The place that [deviceId] already has is its own. */
    private fun isFullFor(deviceId: String?): Boolean {
        val taken = room.participants.count { deviceId == null || deviceIds[it.id] != deviceId }
        return taken >= room.settings.maxParticipants
    }

    private fun roomChanged() = Delivery(null, HostMessage.RoomChanged(room))

    private fun isWithinLimit(participantId: String) =
        participantId == hostId || limits.getOrPut(participantId) { RateLimit() }.allows(now())

    private fun isWithinReportLimit(participantId: String) = participantId == hostId ||
        reportLimits.getOrPut(participantId) { RateLimit(MAX_REPORTS_AT_ONCE, MILLIS_PER_REPORT) }.allows(now())

    private fun isRejoinToken(participantId: String, token: String?): Boolean {
        val expected = rejoinTokens[participantId] ?: return false
        return isSecretEqual(expected, token)
    }

    private fun isSecretEqual(expected: String, received: String?) =
        received != null && MessageDigest.isEqual(expected.toByteArray(), received.toByteArray())

    /** Lets a few messages through at once, and then one every [millisPerMessage]. */
    private class RateLimit(
        private val atOnce: Int = MAX_MESSAGES_AT_ONCE,
        private val millisPerMessage: Long = MILLIS_PER_MESSAGE,
    ) {
        private var available = atOnce.toDouble()
        private var lastMillis: Long? = null

        fun allows(nowMillis: Long): Boolean {
            val elapsed = nowMillis - (lastMillis ?: nowMillis)
            lastMillis = nowMillis
            available = minOf(atOnce.toDouble(), available + elapsed.toDouble() / millisPerMessage)
            if (available < 1) return false
            available--
            return true
        }
    }

    companion object {
        val REACTIONS = listOf("😂", "❤️", "😱", "😭", "🔥", "👏", "🤯", "👍", "👎")
        const val MAX_POLL_OPTIONS = 10

        /** Enough for the title of an anime. */
        const val MAX_POLL_OPTION_LENGTH = 100

        /** Those the player can be set to. */
        val SPEEDS = 0.01f..6f

        /** What a participant can ask for. */
        private val POLL_DURATIONS = 10_000L..3_600_000L
        private const val MAX_NAME_LENGTH = 40
        private const val MAX_ID_LENGTH = 64

        /** Those of a Syncplay server have the name of the person in it. */
        private const val MAX_PARTICIPANT_ID_LENGTH = 200
        private const val MAX_CHAT_LENGTH = 500
        private const val MAX_CHAT_LINES = 12
        private val LINE_BREAKS = Regex("\\R")
        private const val MAX_JOIN_REQUESTS = 20
        private const val MAX_TITLE_LENGTH = 200
        private const val MAX_MESSAGES_AT_ONCE = 6
        private const val MILLIS_PER_MESSAGE = 700L

        // Players look at how they go twice a second.
        private const val MAX_REPORTS_AT_ONCE = 10
        private const val MILLIS_PER_REPORT = 300L
        private const val TOKEN_BYTES = 16
        private const val TICKET_BYTES = 32

        private fun newToken(bytes: Int = TOKEN_BYTES): String =
            ByteArray(bytes).also(SecureRandom()::nextBytes).joinToString("") { "%02x".format(it) }

        private fun WatchedContent.cleaned() = copy(
            title = title.cleaned(MAX_TITLE_LENGTH),
            episodeName = episodeName.cleaned(MAX_TITLE_LENGTH),
            sourceName = sourceName.cleaned(MAX_NAME_LENGTH),
            seriesTitle = seriesTitle?.cleaned(MAX_TITLE_LENGTH),
        )

        private fun PlannedAnime.cleaned() = copy(
            title = title.cleaned(MAX_TITLE_LENGTH),
            sourceName = sourceName.cleaned(MAX_NAME_LENGTH),
            seriesTitle = seriesTitle?.cleaned(MAX_TITLE_LENGTH),
        )

        private fun String.cleaned(maxLength: Int) = filterNot(Char::isISOControl).trim().take(maxLength)

        /** Keeps the lines of a message, without letting it take the whole chat. */
        private fun String.cleanedLines() = trim().split(LINE_BREAKS, MAX_CHAT_LINES)
            .joinToString("\n") { line -> line.filterNot(Char::isISOControl).trimEnd() }
            .take(MAX_CHAT_LENGTH)
    }
}
