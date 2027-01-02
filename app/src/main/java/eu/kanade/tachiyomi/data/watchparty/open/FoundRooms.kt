package eu.kanade.tachiyomi.data.watchparty.open

import eu.kanade.tachiyomi.data.watchparty.connection.OnlineAccess
import eu.kanade.tachiyomi.data.watchparty.connection.PartyServer
import eu.kanade.tachiyomi.data.watchparty.connection.RoomInvitation
import eu.kanade.tachiyomi.data.watchparty.friends.Friend

/**
 * @param servers those it was found in, the first one is the best to enter through.
 * @param friend the one who hosts it, if any.
 */
data class OpenRoom(val listing: RoomListing, val servers: List<PartyServer>, val friend: Friend? = null) {
    val id: String get() = listing.roomId

    /** Without the key of an invitation, so it doesn't connect directly to the device of a stranger. */
    fun toInvitation() = RoomInvitation(
        roomId = id,
        name = listing.name,
        lan = null,
        needsPassword = listing.needsPassword,
        online = OnlineAccess(servers),
    )
}

/**
 * Puts together the rooms of several servers. It isn't thread safe.
 *
 * @param servers in the order the user prefers them.
 */
internal class FoundRooms(private val servers: List<PartyServer>) {
    private class Finding(val listing: RoomListing, val seenAtMillis: Long)

    private val findings = servers.associateWith { mutableMapOf<String, Finding>() }

    /** [server] doesn't have any other. */
    fun replace(server: PartyServer, listings: List<RoomListing>, nowMillis: Long) {
        findings.getValue(server).clear()
        listings.forEach { add(server, it, nowMillis) }
    }

    /** Someone could repeat an old listing, so the newest one stays. */
    fun add(server: PartyServer, listing: RoomListing, nowMillis: Long) {
        val rooms = findings.getValue(server)
        val known = rooms[listing.roomId]
        if (known != null && known.listing.at > listing.at) return
        if (known == null && rooms.size >= MAX_ROOMS) return
        rooms[listing.roomId] = Finding(listing, nowMillis)
    }

    /** Those with places left first, then the ones with more people. */
    fun rooms(nowMillis: Long): List<OpenRoom> {
        findings.values.forEach { rooms ->
            rooms.values.removeAll { nowMillis - it.seenAtMillis > MAX_AGE_MILLIS }
        }
        return findings.values.flatMap { it.keys }.distinct().mapNotNull { id ->
            val places = servers.filter { id in findings.getValue(it) }
            val newest = places.map { findings.getValue(it).getValue(id).listing }.maxBy(RoomListing::at)
            // The ones that say it's gone are kept until they are old, or an older listing would bring it back.
            if (newest.isGone) null else OpenRoom(newest, places)
        }.sortedWith(
            compareBy<OpenRoom> { it.listing.isFull }
                .thenByDescending { it.listing.people }
                .thenBy { it.listing.name }
                .thenBy(OpenRoom::id),
        )
    }

    private companion object {
        const val MAX_ROOMS = 200
        const val MAX_AGE_MILLIS = 180_000L
    }
}
