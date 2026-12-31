package eu.kanade.tachiyomi.data.watchparty

import eu.kanade.tachiyomi.data.watchparty.room.Participant
import eu.kanade.tachiyomi.data.watchparty.room.PlaybackState
import eu.kanade.tachiyomi.data.watchparty.room.PlayerStatus
import eu.kanade.tachiyomi.data.watchparty.room.RoomSettings
import eu.kanade.tachiyomi.data.watchparty.room.WatchPartyRoom
import eu.kanade.tachiyomi.data.watchparty.sync.PersonState
import eu.kanade.tachiyomi.data.watchparty.sync.countApart
import eu.kanade.tachiyomi.data.watchparty.sync.millisBehind
import eu.kanade.tachiyomi.data.watchparty.sync.peopleInOrder
import eu.kanade.tachiyomi.data.watchparty.sync.state
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PersonSyncTest {
    private val room = WatchPartyRoom(
        id = "room",
        name = "Friday",
        hostId = "host",
        settings = RoomSettings(),
        participants = emptyList(),
        playback = PlaybackState(60_000, isPlaying = true, atHostMillis = 0, sequence = 1),
    )
    private val ana =
        Participant("ana", "Ana", status = PlayerStatus.Playing, positionMillis = 60_000, atHostMillis = 0)

    @Test
    fun `those who go together are in sync however long ago they told it`() {
        assertEquals(0, room.millisBehind(ana, 30_000))
        assertEquals(0, room.millisBehind(ana.copy(positionMillis = 58_500), 30_000))
    }

    @Test
    fun `it tells who is behind and who is ahead`() {
        assertEquals(20_000, room.millisBehind(ana.copy(positionMillis = 40_000), 30_000))
        assertEquals(-20_000, room.millisBehind(ana.copy(positionMillis = 80_000), 30_000))
        assertEquals(30_000, room.millisBehind(ana.copy(status = PlayerStatus.PausedAlone), 30_000))
    }

    @Test
    fun `there is nothing to compare for the host, nor for who isn't watching the same`() {
        assertNull(room.millisBehind(ana.copy(id = "host"), 0))
        assertNull(room.millisBehind(ana.copy(positionMillis = null), 0))
        assertNull(room.millisBehind(ana.copy(isConnected = false), 0))
        assertNull(room.copy(playback = null).millisBehind(ana, 0))
    }

    @Test
    fun `a person has a single state`() {
        assertEquals(PersonState.InSync, ana.state(millisBehind = 0))
        assertEquals(PersonState.Behind, ana.state(millisBehind = 8_000))
        assertEquals(PersonState.Ahead, ana.state(millisBehind = -8_000))
        assertEquals(PersonState.Playing, ana.state(millisBehind = null))
        assertEquals(PersonState.Disconnected, ana.copy(isConnected = false).state(millisBehind = null))
        assertEquals(PersonState.NotWatching, ana.copy(status = null).state(millisBehind = null))
        assertEquals(PersonState.PausedAlone, ana.copy(status = PlayerStatus.PausedAlone).state(millisBehind = 8_000))
    }

    @Test
    fun `only those who watch with the host can be apart from it`() {
        assertNull(countApart(listOf(PersonState.WatchingOther, PersonState.Disconnected)))
        assertEquals(0, countApart(listOf(PersonState.InSync, PersonState.Paused, PersonState.NotWatching)))
        assertEquals(2, countApart(listOf(PersonState.InSync, PersonState.Loading, PersonState.Behind)))
    }

    @Test
    fun `the host and this user go first, and whoever isn't there last`() {
        val people = listOf(ana.copy(id = "gone", isConnected = false), ana, ana.copy(id = "me"), ana.copy(id = "host"))
        val order = room.copy(participants = people).peopleInOrder(selfId = "me").map(Participant::id)
        assertEquals(listOf("host", "me", "ana", "gone"), order)
    }
}
