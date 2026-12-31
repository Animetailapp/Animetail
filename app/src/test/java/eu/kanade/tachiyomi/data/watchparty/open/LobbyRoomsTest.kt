package eu.kanade.tachiyomi.data.watchparty.open

import eu.kanade.tachiyomi.data.watchparty.connection.LanAddress
import eu.kanade.tachiyomi.data.watchparty.connection.PartyServer
import eu.kanade.tachiyomi.data.watchparty.connection.RoomInvitation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class LobbyRoomsTest {
    private val both = open("Both", key = "AAAA", title = "Bleach")
    private val far = open("Far", key = "BBBB", title = "Akira")
    private val rooms = LobbyRooms(
        nearby = listOf(NearbyRoom(RoomInvitation(both.id, "Both", LanAddress("192.168.1.2", 4_000), false))),
        open = listOf(both, far),
    )

    private fun open(name: String, key: String, title: String) =
        OpenRoom(
            RoomListing(name = name, host = "Host", title = title, places = 4, key = key),
            listOf(PartyServer.Public),
        )

    private fun shown(filter: RoomFilter, anime: String = "") =
        rooms.shown(filter, anime).map { if (it.isNearby) "near ${it.name}" else it.name }

    @Test
    fun `a room of the same network that is also open shows up once`() {
        assertEquals(listOf("near Both", "Far"), shown(RoomFilter.All))
        assertEquals(listOf("near Both"), shown(RoomFilter.Nearby))
    }

    @Test
    fun `it's also found by what only the open one tells`() {
        assertEquals(listOf("near Both"), shown(RoomFilter.All, "blea"))
        assertEquals(listOf("near Both", "Far"), shown(RoomFilter.WithPlaces))
        assertFalse(rooms.isEmpty)
    }

    @Test
    fun `one of the same network can also be entered through its servers`() {
        val invitation = rooms.shown(RoomFilter.Nearby, "").single().invitation
        assertEquals(listOf(PartyServer.Public), invitation.online?.servers)
        assertEquals("192.168.1.2", invitation.lan?.host)
    }

    @Test
    fun `a hidden room is counted once and only while it's open`() {
        val near = NearbyRoom(RoomInvitation(both.id, "Both", LanAddress("192.168.1.2", 4_000), false))
        val left = LobbyRooms(listOf(near), listOf(both, far), hidden = setOf(both.id, "closed"))
        assertEquals(1, left.hiddenCount)
        assertEquals(listOf(far.id), left.shown(RoomFilter.All, "").map(LobbyRoom::id))
        assertNull(left.find(both.id))
    }

    @Test
    fun `it's found by its name or its host too, whatever the order of the words`() {
        assertEquals(listOf("Far"), shown(RoomFilter.All, " far "))
        assertEquals(listOf("near Both", "Far"), shown(RoomFilter.All, "host"))
        assertEquals(listOf("Far"), shown(RoomFilter.All, "HOST aki"))
        assertEquals(emptyList<String>(), shown(RoomFilter.All, "akira both"))
    }

    @Test
    fun `each filter tells how many rooms it leaves`() {
        assertEquals(2, rooms.counts("")[RoomFilter.All])
        assertEquals(1, rooms.counts("")[RoomFilter.Nearby])
        assertEquals(0, rooms.counts("")[RoomFilter.Watching])
        assertEquals(0, rooms.counts("akira")[RoomFilter.Nearby])
    }
}
