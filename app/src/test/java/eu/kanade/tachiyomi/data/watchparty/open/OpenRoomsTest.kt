package eu.kanade.tachiyomi.data.watchparty.open

import eu.kanade.tachiyomi.data.watchparty.Following
import eu.kanade.tachiyomi.data.watchparty.PartyEntry
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.connection.PartyServer
import eu.kanade.tachiyomi.data.watchparty.connection.Relay
import eu.kanade.tachiyomi.data.watchparty.connection.RoomKeys
import eu.kanade.tachiyomi.data.watchparty.revealedBy
import eu.kanade.tachiyomi.data.watchparty.room.Participant
import eu.kanade.tachiyomi.data.watchparty.room.RoomSettings
import eu.kanade.tachiyomi.data.watchparty.room.WatchPartyRoom
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import tachiyomi.domain.entries.anime.model.AnimeCover

class OpenRoomsTest {
    private val keys = RoomKeys.generate()
    private val content = WatchedContent("Second season", 3.0, "Episode 3", "Source", seriesTitle = "Frieren")
    private val inRoom = WatchPartyState.InRoom(
        room = WatchPartyRoom(
            id = keys.roomId,
            name = "Friday",
            hostId = "host",
            participants = listOf(Participant("host", "Ana"), Participant("luis", "Luis", isConnected = false)),
            content = content,
        ),
        selfId = "host",
        isListed = true,
        following = Following.Synced,
    )
    private val listing = inRoom.toListing(needsPassword = false)!!

    private fun listing(name: String, people: Int = 1, at: Long = 1, keys: RoomKeys = RoomKeys.generate()) =
        listing.copy(name = name, people = people).signedBy(keys, at)

    @Test
    fun `a listing says what the room watches`() {
        assertEquals("Frieren · Second season" to "3", listing.title to listing.episode)
        assertEquals(1 to 8, listing.people to listing.places)
    }

    @Test
    fun `what the host watches in private is never listed`() {
        listOf(Following.Private, Following.NotShared, Following.OtherContent).forEach { following ->
            val hidden = inRoom.copy(following = following).toListing(needsPassword = false)!!
            assertNull(hidden.title)
            assertNull(hidden.episode)
        }
    }

    @Test
    fun `what the room watches is still told while the host is out of the player`() {
        val away = inRoom.copy(following = Following.NoPlayer, isDiscoverable = true)
        assertEquals("Frieren · Second season", away.toListing(needsPassword = false)?.title)
        val glimpse = away.toGlimpse("mark")!!
        assertEquals("Second season", glimpse.anime?.title)
        assertNotEquals(true, glimpse.isPlaying)
    }

    @Test
    fun `an anime the room was told about is revealed once it becomes private`() {
        fun entry(content: WatchedContent, isPrivate: Boolean) =
            PartyEntry(1, 1, content, mockk<AnimeCover>(), isPrivate, isDownloaded = false)
        val nextEpisode = content.copy(episodeNumber = 4.0, episodeName = "Episode 4")
        assertTrue(entry(nextEpisode, isPrivate = true).revealedBy(content))
        assertFalse(entry(nextEpisode, isPrivate = false).revealedBy(content))
        assertFalse(entry(content.copy(title = "Another"), isPrivate = true).revealedBy(content))
        assertFalse(entry(content, isPrivate = true).revealedBy(null))
    }

    @Test
    fun `the devices of the same network are told the same, and nothing private`() {
        val near = inRoom.copy(isDiscoverable = true, isListed = null)
        val glimpse = near.toGlimpse("mark")!!
        assertEquals("Frieren · Second season" to "mark", glimpse.listing.title to glimpse.listing.mark)
        assertEquals("Second season", glimpse.anime?.title)

        val hidden = near.copy(following = Following.Private).toGlimpse("mark")!!
        assertNull(hidden.listing.title)
        assertNull(hidden.anime)
        assertNull(hidden.isPlaying)
        assertNull(near.copy(isDiscoverable = false).toGlimpse("mark"))
    }

    @Test
    fun `only rooms that are visible and let people in are listed`() {
        assertNull(inRoom.copy(isListed = false).toListing(needsPassword = false))
        assertNull(inRoom.copy(isListed = null).toListing(needsPassword = false))
        val locked = inRoom.room.copy(settings = RoomSettings(isLocked = true))
        assertNull(inRoom.copy(room = locked).toListing(needsPassword = false))
    }

    @Test
    fun `nobody can change the listing of somebody else`() {
        val signed = listing.signedBy(keys, 5)
        assertEquals(signed, RoomListing.parse(signed.toText()))
        assertEquals(keys.roomId, signed.roomId)
        assertNull(RoomListing.parse(signed.copy(title = "Something else").toText()))
        assertNull(RoomListing.parse(signed.copy(at = 6).toText()))
        assertNull(RoomListing.parse(signed.copy(key = listing("Another").key).toText()))
        assertNull(RoomListing.parse(listing.toText()))
        assertNull(RoomListing.parse("{"))
    }

    @Test
    fun `long texts are signed as the server keeps them`() {
        val long = content.copy(
            title = "a".repeat(109) + "🎬".repeat(20),
            episodeNumber = -1.0,
            episodeName = "b".repeat(200),
        )
        val signed = inRoom.copy(
            room = inRoom.room.copy(content = long),
        ).toListing(needsPassword = true)!!.signedBy(keys, 1)
        assertEquals(119, signed.title!!.length)
        assertEquals(80, signed.episode!!.length)
        assertEquals(signed, RoomListing.parse(signed.toText()))
    }

    @Test
    fun `what isn't valid doesn't hide the other rooms`() {
        val signed = listing.signedBy(keys, 5)
        val answer = """{"rooms":[{"name":1},"text",${listing.toText()},${signed.toText()}]}"""
        assertEquals(listOf(signed), RoomListing.parseAll(answer))
        assertEquals(emptyList<RoomListing>(), RoomListing.parseAll("[]"))
    }

    @Test
    fun `a room of several servers appears once, with the best one first`() {
        val found = FoundRooms(listOf(PartyServer.Public, Relay.Animetail))
        found.replace(Relay.Animetail, listOf(listing("Old", at = 1, keys = keys)), nowMillis = 0)
        found.add(PartyServer.Public, listing("New", at = 2, keys = keys), nowMillis = 0)
        val room = found.rooms(0).single()
        assertEquals("New", room.listing.name)
        assertEquals(listOf(PartyServer.Public, Relay.Animetail), room.servers)
        assertNull(room.toInvitation().online?.key)
    }

    @Test
    fun `a room that was closed doesn't come back with an old listing`() {
        val found = FoundRooms(listOf(PartyServer.Public))
        val old = listing("Friday", at = 1, keys = keys)
        found.add(PartyServer.Public, old, nowMillis = 0)
        found.add(PartyServer.Public, listing("Friday", people = 0, at = 2, keys = keys), nowMillis = 1)
        found.add(PartyServer.Public, old, nowMillis = 2)
        assertEquals(emptyList<OpenRoom>(), found.rooms(2))
    }

    @Test
    fun `rooms nobody talks about any more go away, and full ones go last`() {
        val found = FoundRooms(listOf(Relay.Animetail))
        val rooms = listOf(listing("Full", people = 8), listing("Two", people = 2), listing("Five", people = 5))
        found.replace(Relay.Animetail, rooms, nowMillis = 0)
        assertEquals(listOf("Five", "Two", "Full"), found.rooms(0).map { it.listing.name })
        assertEquals(emptyList<OpenRoom>(), found.rooms(200_000))
    }
}
