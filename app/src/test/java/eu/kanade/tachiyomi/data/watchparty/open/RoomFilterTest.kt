package eu.kanade.tachiyomi.data.watchparty.open

import eu.kanade.tachiyomi.data.watchparty.connection.RoomKeys
import eu.kanade.tachiyomi.data.watchparty.friends.Friend
import eu.kanade.tachiyomi.data.watchparty.friends.FriendKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class RoomFilterTest {
    private val ana = Friend(FriendKey.new(), "Ana")

    private fun room(name: String, title: String? = null, people: Int = 1, key: String? = null): OpenRoom {
        val keys = RoomKeys.generate()
        val listing = RoomListing(name = name, host = "", title = title, people = people, places = 2)
        return OpenRoom(
            listing.signedBy(keys, 1).copy(mark = key?.let { FriendKey.mark(it, keys.roomId) }),
            servers = emptyList(),
        )
    }

    private val rooms = listOf(
        room("full", "Pokémon", people = 2),
        room("stranger", "Frieren", key = FriendKey.new()),
        room("friend", key = ana.key),
    ).withFriends(listOf(ana))

    private fun names(filter: RoomFilter, query: String = "") =
        LobbyRooms(nearby = emptyList(), open = rooms).shown(filter, query).map(LobbyRoom::name)

    @Test
    fun `the rooms of friends go first`() {
        assertEquals(listOf("friend", "full", "stranger"), names(RoomFilter.All))
        assertEquals(listOf(ana, null, null), rooms.map { it.friend })
    }

    @Test
    fun `each filter leaves only its rooms`() {
        assertEquals(listOf("friend"), names(RoomFilter.Friends))
        assertEquals(listOf("friend", "stranger"), names(RoomFilter.WithPlaces))
    }

    @Test
    fun `an anime is found without its accents`() {
        assertEquals(listOf("full"), names(RoomFilter.All, " POKEMON "))
        assertEquals(emptyList<String>(), names(RoomFilter.WithPlaces, "pokemon"))
    }

    @Test
    fun `the mark of a friend doesn't work in another room`() {
        val friendly = rooms.first()
        val copied = room("copied").let { it.copy(listing = it.listing.copy(mark = friendly.listing.mark)) }
        assertEquals(listOf(null), listOf(copied).withFriends(listOf(ana)).map { it.friend })
    }

    @Test
    fun `a listing is valid with and without its mark, as older servers drop it`() {
        val listing = rooms.first().listing
        assertNotNull(RoomListing.parse(listing.toText()))
        assertNotNull(RoomListing.parse(listing.copy(mark = null).toText()))
    }
}
