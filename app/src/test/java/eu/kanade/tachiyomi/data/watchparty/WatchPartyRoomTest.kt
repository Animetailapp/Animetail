package eu.kanade.tachiyomi.data.watchparty

import eu.kanade.tachiyomi.data.watchparty.room.BlockedPerson
import eu.kanade.tachiyomi.data.watchparty.room.HostMessage
import eu.kanade.tachiyomi.data.watchparty.room.HostedRoom
import eu.kanade.tachiyomi.data.watchparty.room.NewPoll
import eu.kanade.tachiyomi.data.watchparty.room.ParticipantMessage
import eu.kanade.tachiyomi.data.watchparty.room.PlannedAnime
import eu.kanade.tachiyomi.data.watchparty.room.PlayerStatus
import eu.kanade.tachiyomi.data.watchparty.room.PollOption
import eu.kanade.tachiyomi.data.watchparty.room.RemovalReason
import eu.kanade.tachiyomi.data.watchparty.room.RoomSettings
import eu.kanade.tachiyomi.data.watchparty.room.WatchPartyCodec
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import eu.kanade.tachiyomi.data.watchparty.room.tieBreaker
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WatchPartyRoomTest {
    private var now = 1_000L

    private fun room(settings: RoomSettings = RoomSettings(approveJoins = false)) =
        HostedRoom("room", "Friday", HOST, "Host", settings) { now }

    private fun HostedRoom.join(id: String, token: String? = null) =
        onMessage(id, ParticipantMessage.Join(id, token, "Name of $id")).first().message

    @Test
    fun `whoever joins waits until the host accepts`() {
        val room = room(RoomSettings(approveJoins = true))
        assertEquals(HostMessage.WaitingForApproval, room.join("ana"))
        assertEquals(1, room.room.participants.size)
        assertTrue(room.onMessage("ana", ParticipantMessage.Chat("hi")).isEmpty())
        assertEquals(HostMessage.Pong(5, now), room.onMessage("ana", ParticipantMessage.Ping(5)).single().message)

        room.answerJoinRequest("ana", accept = true)
        assertEquals(listOf(HOST, "ana"), room.room.participants.map { it.id })
        assertTrue(room.joinRequests.isEmpty())
    }

    @Test
    fun `an invitation lets in without asking until its guest is expelled`() {
        val room = room(RoomSettings(approveJoins = true))
        val ticket = room.ticket
        fun joinWithTicket(id: String) =
            room.onMessage(id, ParticipantMessage.Join(id, null, "Name of $id", ticket)).first().message
        assertTrue(joinWithTicket("ana") is HostMessage.Welcome)

        room.expel("ana")
        assertEquals(HostMessage.WaitingForApproval, joinWithTicket("ana again"))
    }

    @Test
    fun `an invitation that was renewed asks the host, also in a room that doesn't`() {
        var isOpen = true
        val settings = RoomSettings(approveJoins = false)
        val room = HostedRoom("room", "Friday", HOST, "Host", settings, isOpenToAnyone = { isOpen }) { now }
        fun enter(id: String, ticket: String?) =
            room.onMessage(id, ParticipantMessage.Join(id, null, id, ticket)).first().message
        val old = room.ticket
        assertTrue(enter("ana", old) is HostMessage.Welcome)
        room.renewTicket()
        assertEquals(2, room.room.participants.size)
        assertEquals(HostMessage.WaitingForApproval, enter("luis", old))
        assertTrue(enter("eva", room.ticket) is HostMessage.Welcome)

        assertTrue(enter("nearby", null) is HostMessage.Welcome)
        isOpen = false
        assertEquals(HostMessage.WaitingForApproval, enter("stranger", null))
    }

    @Test
    fun `nobody joins a full or locked room`() {
        val full = room(RoomSettings(approveJoins = false, maxParticipants = 2)).apply { join("ana") }
        assertEquals(HostMessage.Removed(RemovalReason.RoomFull), full.join("luis"))
        val locked = room(RoomSettings(approveJoins = false, isLocked = true))
        assertEquals(HostMessage.Removed(RemovalReason.RoomLocked), locked.join("ana"))
    }

    @Test
    fun `coming back needs the token of the participant`() {
        val room = room()
        val token = (room.join("ana") as HostMessage.Welcome).rejoinToken
        room.onDisconnected("ana")
        assertFalse(room.room.participants.last().isConnected)

        assertEquals(HostMessage.Removed(RemovalReason.Refused), room.join("ana", token = "guess"))
        assertTrue(room.join("ana", token) is HostMessage.Welcome)
        assertTrue(room.room.participants.last().isConnected)
    }

    @Test
    fun `using the id of another doesn't take them out of the room`() {
        val room = room().apply { join("ana") }
        listOf(HOST, "ana").forEach { id ->
            assertEquals(HostMessage.Removed(RemovalReason.Refused), room.join(id))
            assertTrue(room.onDisconnected(id).isEmpty())
        }
        assertTrue(room.room.participants.all { it.isConnected })
        room.onDisconnected("ana")
        assertFalse(room.room.participants.last().isConnected)
    }

    @Test
    fun `an endless id is refused`() {
        assertEquals(HostMessage.Removed(RemovalReason.Refused), room().join("a".repeat(60_000)))
    }

    @Test
    fun `a new name reaches everyone and stays after coming back`() {
        val room = room()
        val token = (room.join("ana") as HostMessage.Welcome).rejoinToken
        assertTrue(room.onMessage("ana", ParticipantMessage.Rename("  ")).isEmpty())
        val told = room.onMessage("ana", ParticipantMessage.Rename(" Ana ")).single()
        assertEquals(null, told.participantId)
        assertEquals("Ana", room.room.participants.find { it.id == "ana" }?.name)

        room.onDisconnected("ana")
        room.onMessage("ana", ParticipantMessage.Join("ana", token, "Anita"))
        assertEquals("Anita", room.room.participants.find { it.id == "ana" }?.name)
    }

    @Test
    fun `nobody can pose as the host`() {
        assertEquals(HostMessage.Removed(RemovalReason.Refused), room().join(HOST))
    }

    @Test
    fun `an expelled participant can't come back`() {
        val room = room()
        val token = (room.join("ana") as HostMessage.Welcome).rejoinToken
        room.expel("ana")
        assertEquals(1, room.room.participants.size)
        assertEquals(HostMessage.Removed(RemovalReason.Refused), room.join("ana", token))
    }

    @Test
    fun `everybody keeps their mark, also after waiting for the host`() {
        val room = HostedRoom("room", "Friday", HOST, "Host", RoomSettings(approveJoins = true), "host mark") { now }
        room.onMessage("ana", ParticipantMessage.Join("ana", null, "Ana", personMark = "ana mark"))
        room.answerJoinRequest("ana", accept = true)
        room.onMessage("luis", ParticipantMessage.Join("luis", null, "Luis", room.ticket, personMark = "luis mark"))
        assertEquals(listOf("host mark", "ana mark", "luis mark"), room.room.participants.map { it.personMark })
    }

    @Test
    fun `the host can let in someone it refused or expelled`() {
        val room = room(RoomSettings(approveJoins = true))
        fun ask(id: String) =
            room.onMessage(id, ParticipantMessage.Join(id, null, "Ana", deviceId = "phone")).first().message
        ask("ana")
        room.answerJoinRequest("ana", accept = false)
        assertEquals(mapOf("phone" to "Ana"), room.refusedPeople)
        assertEquals(HostMessage.Removed(RemovalReason.Refused), ask("ana 2"))

        room.letBackIn("phone")
        assertTrue(room.refusedPeople.isEmpty())
        assertTrue(ask("ana 3") is HostMessage.Welcome)

        room.expel("ana 3")
        assertEquals(mapOf("phone" to "Ana"), room.refusedPeople)
        assertEquals(HostMessage.Removed(RemovalReason.Refused), ask("ana 4"))
    }

    @Test
    fun `whoever loses the connection while entering comes back as the same one`() {
        val room = room(RoomSettings(approveJoins = true))
        fun join(device: String?) = ParticipantMessage.Join("ana", null, "Ana", deviceId = device)
        fun ask(device: String?) = room.onMessage("ana", join(device)).first().message
        assertEquals(HostMessage.WaitingForApproval, ask("phone"))
        assertTrue(room.mayRejoin(join("phone")))
        assertFalse(room.mayRejoin(join("another")))
        assertFalse(room.mayRejoin(join(null)))

        // The host let them in, but it never got to them.
        room.answerJoinRequest("ana", accept = true)
        assertTrue(ask("phone") is HostMessage.Welcome)
        assertEquals(2, room.room.participants.size)

        room.onMessage("ana", ParticipantMessage.Ping(1))
        assertFalse(room.mayRejoin(join("phone")))
    }

    @Test
    fun `a device that enters again takes its own place`() {
        val room = room()
        fun join(id: String, device: String) =
            room.onMessage(id, ParticipantMessage.Join(id, null, "Phone", deviceId = device))
        join("before", "phone")
        join("other", "tablet")
        room.mute("before", true)
        room.onDisconnected("before")

        assertTrue(join("after", "phone").any { it.participantId == "after" && it.message is HostMessage.Welcome })
        assertEquals(listOf(HOST, "other", "after"), room.room.participants.map { it.id })
        assertTrue(room.room.participants.last().isMuted)

        // Losing the connection still shows for the one that is left.
        room.onDisconnected("after")
        assertFalse(room.room.participants.last().isConnected)
    }

    @Test
    fun `whoever was refused or expelled needs an invitation to ask again`() {
        val room = room(RoomSettings(approveJoins = true))
        fun ask(id: String, ticket: String? = null) =
            room.onMessage(id, ParticipantMessage.Join(id, null, id, ticket, deviceId = "phone")).first().message
        assertEquals(HostMessage.WaitingForApproval, ask("ana"))
        room.answerJoinRequest("ana", accept = false)
        assertEquals(HostMessage.Removed(RemovalReason.Refused), ask("ana 2"))
        assertTrue(ask("ana 3", room.ticket) is HostMessage.Welcome)
        room.expel("ana 3")
        assertEquals(HostMessage.Removed(RemovalReason.Refused), ask("ana 4"))
    }

    @Test
    fun `a blocked person can't enter, not even with an invitation`() {
        val blocked = mutableSetOf<String>()
        val room = HostedRoom("room", "Friday", HOST, "Host", RoomSettings(), isBlocked = blocked::contains) { now }
        fun join(id: String) =
            room.onMessage(
                id,
                ParticipantMessage.Join(id, null, "Ana", room.ticket, deviceId = "phone"),
            ).first().message
        assertTrue(join("ana") is HostMessage.Welcome)
        val person = room.personToBlock("ana")!!
        assertEquals(BlockedPerson("phone", "Ana"), person)
        blocked += person.deviceId
        room.expel("ana")
        assertEquals(HostMessage.Removed(RemovalReason.Refused), join("ana again"))
    }

    @Test
    fun `only the host controls the playback, at any speed of its player`() {
        val room = room().apply { join("ana") }
        val pause = ParticipantMessage.ControlPlayback(5_000, isPlaying = false, speed = 6f)
        room.watch(WatchedContent("Frieren", 5.0, "Episode 5", "One"), 0)
        assertTrue(room.onMessage("ana", pause).isEmpty())
        assertTrue(room.onMessage(HOST, pause).isNotEmpty())
        assertEquals(5_000, room.room.playback?.positionMillis)
    }

    @Test
    fun `whoever leaves is sent away, so the connection ends too`() {
        val room = room().apply { join("ana") }
        val removed = room.onMessage("ana", ParticipantMessage.Leave).first()
        assertEquals("ana" to HostMessage.Removed(RemovalReason.Refused), removed.participantId to removed.message)
        assertFalse(room.knows("ana"))
    }

    @Test
    fun `the id of the host or of someone who is away can't be used`() {
        val room = room()
        val token = (room.join("ana") as HostMessage.Welcome).rejoinToken
        room.onDisconnected("ana")
        fun isTaken(id: String, token: String? = null) = room.isTaken(ParticipantMessage.Join(id, token, "Eve"))
        assertTrue(isTaken(HOST))
        assertTrue(isTaken("ana"))
        assertTrue(isTaken("a".repeat(60_000)))
        assertFalse(isTaken("ana", token))
        assertFalse(isTaken("eve"))
    }

    @Test
    fun `a device doesn't find the room full because of its own place`() {
        val room = room(RoomSettings(approveJoins = false, maxParticipants = 2))
        fun join(id: String, device: String) =
            room.onMessage(id, ParticipantMessage.Join(id, null, id, deviceId = device))
        join("ana", "phone")
        assertEquals(HostMessage.Removed(RemovalReason.RoomFull), join("luis", "tablet").first().message)
        assertTrue(join("ana again", "phone").any { it.message is HostMessage.Welcome })
        assertEquals(listOf(HOST, "ana again"), room.room.participants.map { it.id })
    }

    @Test
    fun `leaving and entering again doesn't take away the mute`() {
        val room = room()
        fun join(id: String) = room.onMessage(id, ParticipantMessage.Join(id, null, id, deviceId = "phone"))
        fun isMuted(id: String) = room.room.participants.first { it.id == id }.isMuted
        join("ana")
        room.mute("ana", isMuted = true)
        room.onMessage("ana", ParticipantMessage.Leave)
        join("ana again")
        assertTrue(isMuted("ana again"))

        room.mute("ana again", isMuted = false)
        room.onMessage("ana again", ParticipantMessage.Leave)
        join("ana once more")
        assertFalse(isMuted("ana once more"))
    }

    @Test
    fun `whoever left can still be blocked`() {
        val room = room()
        room.onMessage("ana", ParticipantMessage.Join("ana", null, "Ana", deviceId = "phone"))
        room.onMessage("ana", ParticipantMessage.Leave)
        assertEquals(BlockedPerson("phone", "Ana"), room.personToBlock("ana"))
    }

    @Test
    fun `reports without end don't reach the others, nor use up the chat`() {
        val room = room().apply { join("ana") }
        val told = (1..100).count {
            now++
            room.onMessage("ana", ParticipantMessage.ReportStatus(PlayerStatus.Playing, it * 1_000L)).isNotEmpty()
        }
        assertEquals(10, told)
        assertTrue(room.onMessage("ana", ParticipantMessage.Chat("hi")).isNotEmpty())
    }

    @Test
    fun `a poll ends when the only one left to vote leaves`() {
        val room = room().apply { listOf("ana", "luis").forEach { join(it) } }
        val options = listOf("Yes", "No").map { PollOption(it) }
        room.startPoll(NewPoll("Again?", options, null, false, allowsChanges = false, endsWhenAllVote = true))
        val id = room.room.poll!!.id
        listOf(HOST, "ana").forEach { room.onMessage(it, ParticipantMessage.Vote(id, setOf(0))) }
        assertFalse(room.room.poll!!.isClosed)
        room.onMessage("luis", ParticipantMessage.Leave)
        assertTrue(room.room.poll!!.isClosed)
    }

    @Test
    fun `what a newer version says is left aside`() {
        val message = """{"type":"dance","style":"tango"}""".toByteArray()
        assertEquals(ParticipantMessage.Unknown, WatchPartyCodec.decodeParticipantMessage(message))
        assertEquals(HostMessage.Unknown, WatchPartyCodec.decodeHostMessage(message))
        val removed = """{"type":"removed","reason":"Bored"}""".toByteArray()
        assertEquals(HostMessage.Removed(RemovalReason.Refused), WatchPartyCodec.decodeHostMessage(removed))
        RemovalReason.entries.map(HostMessage::Removed).forEach {
            assertEquals(it, WatchPartyCodec.decodeHostMessage(WatchPartyCodec.encode(it)))
        }
    }

    @Test
    fun `muted participants and floods don't reach the chat`() {
        val room = room().apply { join("ana") }
        val sent = (1..20).count { room.onMessage("ana", ParticipantMessage.Chat("hi $it")).isNotEmpty() }
        assertEquals(6, sent)
        now += 60_000
        assertTrue(room.onMessage("ana", ParticipantMessage.Chat("hi")).isNotEmpty())
        room.mute("ana", isMuted = true)
        assertTrue(room.onMessage("ana", ParticipantMessage.Chat("hi")).isEmpty())
    }

    @Test
    fun `strangers can't send anything`() {
        assertTrue(room().onMessage("stranger", ParticipantMessage.Chat("hi")).isEmpty())
    }

    private fun HostedRoom.poll(
        durationMillis: Long? = 30_000,
        allowsSeveral: Boolean = false,
        allowsChanges: Boolean = true,
    ): String {
        val options = listOf("Yes", "No", "Maybe").map { PollOption(it) }
        startPoll(NewPoll("Another one?", options, durationMillis, allowsSeveral, allowsChanges))
        return room.poll!!.id
    }

    @Test
    fun `participants only start polls when the host lets them, one at a time`() {
        val room = room().apply { join("ana") }
        val poll = NewPoll("Another one?", listOf(PollOption("Yes"), PollOption("No")), 1, false, true)
        fun ask() = room.onMessage("ana", ParticipantMessage.StartPoll(poll))
        assertTrue(ask().isEmpty())

        room.changeSettings(room.room.settings.copy(participantsCanStartPolls = true))
        ask()
        val started = room.room.poll!!
        assertEquals("ana", started.authorId)
        assertEquals(now + 10_000, started.endsAtHostMillis)
        assertTrue(ask().isEmpty())
        room.onMessage("ana", ParticipantMessage.ClosePoll(started.id))
        assertTrue(room.room.poll!!.isClosed)

        val own = room.poll()
        assertTrue(room.onMessage("ana", ParticipantMessage.ClosePoll(own)).isEmpty())
    }

    private fun HostedRoom.vote(poll: String, vararg options: Int, id: String = "ana") =
        onMessage(id, ParticipantMessage.Vote(poll, options.toSet()))

    @Test
    fun `each participant has one vote until the poll ends`() {
        val room = room().apply { join("ana") }
        val poll = room.poll()
        room.vote(poll, 0)
        room.vote(poll, 1)
        room.vote(poll, 7)
        room.vote(poll, 0, 1)
        assertEquals(mapOf("ana" to setOf(1)), room.room.poll?.votes)

        now += 30_000
        assertTrue(room.vote(poll, 0).isEmpty())
    }

    @Test
    fun `a poll can end once everyone voted, and those that tie are voted again`() {
        val room = room()
        room.join("ana")
        room.join("luis")
        val options = listOf("Yes", "No", "Maybe").map { PollOption(it) }
        room.startPoll(NewPoll("Another one?", options, null, false, true, endsWhenAllVote = true))
        val poll = room.room.poll!!.id
        room.vote(poll, 0)
        room.vote(poll, 1, id = HOST)
        assertFalse(room.room.poll!!.isClosed)
        assertNull(room.room.poll!!.tieBreaker(60_000))

        // Whoever left isn't waited for.
        room.onDisconnected("luis")
        room.vote(poll, 1, id = HOST)
        assertTrue(room.room.poll!!.isClosed)
        assertEquals(listOf("Yes", "No"), room.room.poll!!.tieBreaker(60_000)?.options?.map { it.text })
    }

    @Test
    fun `a poll can take several options, and be open until the host ends it`() {
        val room = room().apply { join("ana") }
        val poll = room.poll(durationMillis = null, allowsSeveral = true)
        now += 3_600_000
        room.vote(poll, 0, 2)
        room.vote(poll, 2, id = HOST)
        assertEquals(setOf(2), room.room.poll?.winners)
        assertEquals(setOf("ana", HOST), room.room.poll?.votersOf(2))
        room.vote(poll)
        assertEquals(setOf(HOST), room.room.poll?.votes?.keys)

        assertTrue(room.removePoll().isEmpty())
        room.closePoll()
        room.removePoll()
        assertNull(room.room.poll)
    }

    @Test
    fun `a final vote can't be changed or taken back`() {
        val room = room().apply { join("ana") }
        val poll = room.poll(allowsChanges = false)
        room.vote(poll, 0)
        room.vote(poll, 1)
        room.vote(poll)
        assertEquals(mapOf("ana" to setOf(0)), room.room.poll?.votes)
    }

    @Test
    fun `friends don't wait when the host lets them in`() {
        fun enter(settings: RoomSettings, mark: String?): HostMessage {
            val room = HostedRoom("room", "Friday", HOST, "Host", settings, isFriend = { it == "friend" }) { now }
            return room.onMessage("ana", ParticipantMessage.Join("ana", null, "Ana", friendMark = mark)).first().message
        }
        val letsIn = RoomSettings(approveJoins = true, letFriendsIn = true)
        assertTrue(enter(letsIn, "friend") is HostMessage.Welcome)
        assertEquals(HostMessage.WaitingForApproval, enter(letsIn, "stranger"))
        assertEquals(HostMessage.WaitingForApproval, enter(letsIn, null))
        assertEquals(HostMessage.WaitingForApproval, enter(letsIn.copy(letFriendsIn = false), "friend"))
        assertEquals(HostMessage.Removed(RemovalReason.RoomLocked), enter(letsIn.copy(isLocked = true), "friend"))
    }

    @Test
    fun `taking out the video leaves the room as at the beginning`() {
        val content = WatchedContent("Frieren", 5.0, "Episode 5", "One")
        val room = room(RoomSettings(approveJoins = false)).apply { join("ana") }
        room.watch(content, 0)
        room.control(5_000, isPlaying = true, speed = 1f)
        val before = room.room.playback!!.sequence

        room.stopWatching()
        assertNull(room.room.content)
        assertNull(room.room.playback)
        assertTrue(room.stopWatching().isEmpty())
        val late = ParticipantMessage.ControlPlayback(9_000, isPlaying = true, speed = 1f)
        assertTrue(room.onMessage(HOST, late).isEmpty())

        val planned = PlannedAnime("Frieren", "One")
        room.plan(planned)
        assertEquals(planned, room.room.planned)
        room.watch(content, 0)
        assertNull(room.room.planned)
        room.control(0, isPlaying = true, speed = 1f)
        assertTrue(room.room.playback!!.sequence > before)
    }

    @Test
    fun `a message keeps its lines, but not too many`() {
        val room = room().apply { join("ana") }
        fun said(text: String) =
            (room.onMessage("ana", ParticipantMessage.Chat(text)).single().message as HostMessage.Chat).text
        assertEquals("one\n\ntwo", said(" one \r\n\u0007\ntwo\n"))
        assertEquals(12, said("line\n".repeat(40)).lines().size)
    }

    private companion object {
        const val HOST = "host"
    }
}
