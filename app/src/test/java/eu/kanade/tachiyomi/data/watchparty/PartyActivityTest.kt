package eu.kanade.tachiyomi.data.watchparty

import eu.kanade.tachiyomi.data.watchparty.activity.PartyActivity
import eu.kanade.tachiyomi.data.watchparty.activity.PartyActivityTracker
import eu.kanade.tachiyomi.data.watchparty.room.HostedRoom
import eu.kanade.tachiyomi.data.watchparty.room.NewPoll
import eu.kanade.tachiyomi.data.watchparty.room.ParticipantMessage
import eu.kanade.tachiyomi.data.watchparty.room.PlannedAnime
import eu.kanade.tachiyomi.data.watchparty.room.PlayerStatus
import eu.kanade.tachiyomi.data.watchparty.room.PollOption
import eu.kanade.tachiyomi.data.watchparty.room.RoomSettings
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PartyActivityTest {
    private var now = 0L
    private val room = HostedRoom("room", "Friday", "host", "Ana", RoomSettings(approveJoins = false)) { now }
    private val tracker = PartyActivityTracker()
    private val content = WatchedContent("Frieren", 5.0, "Episode 5", "One")

    /** What the room tells about [action]. */
    private fun after(action: HostedRoom.() -> Unit): List<PartyActivity> {
        val before = room.room
        room.action()
        return tracker.compare(before, room.room)
    }

    private fun HostedRoom.status(status: PlayerStatus, id: String = "host") =
        onMessage(id, ParticipantMessage.ReportStatus(status))

    private fun play() {
        after { status(PlayerStatus.Playing) }
        after { watch(content, 0) }
        after { control(0, isPlaying = true, speed = 1f) }
    }

    @Test
    fun `starting an episode is told once`() {
        assertEquals(listOf(PartyActivity.Opened("Ana", content)), after { watch(content, 0) })
        assertTrue(after { control(0, isPlaying = true, speed = 1f) }.isEmpty())
        assertTrue(after { watch(content.copy(durationMillis = 60_000), 0) }.isEmpty())
        assertTrue(room.room.playback!!.isPlaying)
    }

    @Test
    fun `pausing and resuming are told with the position`() {
        play()
        now = 10_000
        after { status(PlayerStatus.Paused) }
        assertEquals(
            listOf(PartyActivity.Paused("Ana", 10_000)),
            after { control(10_000, isPlaying = false, speed = 1f) },
        )
        now = 30_000
        after { status(PlayerStatus.Playing) }
        assertEquals(
            listOf(PartyActivity.Resumed("Ana", 10_000)),
            after { control(10_000, isPlaying = true, speed = 1f) },
        )
    }

    @Test
    fun `loading isn't a pause`() {
        play()
        now = 10_000
        after { status(PlayerStatus.Loading) }
        assertTrue(after { control(10_000, isPlaying = false, speed = 1f) }.isEmpty())
        after { status(PlayerStatus.Playing) }
        assertTrue(after { control(10_000, isPlaying = true, speed = 1f) }.isEmpty())
    }

    @Test
    fun `moving the video and changing its speed are told`() {
        play()
        now = 10_000
        assertEquals(PartyActivity.MovedForward("Ana", 95_000), after { control(95_000, true, 1f) }.single())
        assertEquals(PartyActivity.MovedBack("Ana", 20_000), after { control(20_000, true, 1f) }.single())
        assertEquals(PartyActivity.ChangedSpeed("Ana", 1.5f), after { control(20_000, true, 1.5f) }.single())
        assertTrue(PartyActivity.MovedBack("Ana", 1).replaces(PartyActivity.MovedForward("Ana", 9)))
    }

    @Test
    fun `leaving the player and coming back are told`() {
        play()
        assertEquals(PartyActivity.LeftPlayer("Ana"), after { status(PlayerStatus.NoPlayer) }.single())
        now = 5_000
        assertTrue(after { control(5_000, isPlaying = false, speed = 1f) }.isEmpty())
        assertEquals(PartyActivity.CameBack("Ana"), after { status(PlayerStatus.Loading) }.single())
    }

    @Test
    fun `people are told apart from what they do`() {
        assertEquals(PartyActivity.Joined("Luis"), after { onMessage("l", join("Luis")) }.single())
        after { status(PlayerStatus.Playing, "l") }
        assertEquals(PartyActivity.PausedAlone("Luis"), after { status(PlayerStatus.PausedAlone, "l") }.single())
        assertEquals(PartyActivity.CaughtUp("Luis"), after { status(PlayerStatus.Playing, "l") }.single())
        val renamed = after { onMessage("l", ParticipantMessage.Rename("Lu")) }.single()
        assertEquals(PartyActivity.Renamed("Lu", previousName = "Luis"), renamed)
        assertEquals(PartyActivity.LostConnection("Lu"), after { onDisconnected("l") }.single())
        assertEquals(PartyActivity.Left("Lu"), after { remove("l") }.single())
    }

    private fun join(name: String) = ParticipantMessage.Join("l", null, name)

    @Test
    fun `what the host does without a video is told`() {
        val planned = PlannedAnime("Second season", "One", seriesTitle = "Frieren")
        assertEquals(
            listOf(PartyActivity.Planned("Ana", "Frieren · Second season")),
            after { plan(planned) },
        )
        play()
        assertEquals(listOf(PartyActivity.StoppedWatching("Ana")), after { stopWatching() })
        assertTrue(after { stopWatching() }.isEmpty())
        val options = listOf(PollOption("Yes"), PollOption("No"))
        val poll = NewPoll("Another one?", options, null, allowsSeveral = false, allowsChanges = true)
        assertEquals(listOf(PartyActivity.StartedPoll("Ana", "Another one?")), after { startPoll(poll) })
        assertTrue(after { closePoll() }.isEmpty())
        after { startPoll(poll) }
        after { onMessage("host", ParticipantMessage.Vote(this.room.poll!!.id, setOf(1))) }
        assertEquals(listOf(PartyActivity.EndedPoll("Ana", listOf("No"))), after { closePoll() })
    }
}
