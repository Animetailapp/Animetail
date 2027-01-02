package eu.kanade.tachiyomi.data.watchparty.open

/**
 * The rooms to enter: those of the same network and those open to anyone, each of them once.
 *
 * @param hidden the ids of those the user doesn't want to see.
 */
class LobbyRooms(nearby: List<NearbyRoom>, open: List<OpenRoom>, hidden: Set<String> = emptySet()) {
    private val rooms: List<LobbyRoom>

    /** How many of those that are open now aren't shown. */
    val hiddenCount: Int

    init {
        val openById = open.associateBy(OpenRoom::id)
        val nearbyIds = nearby.mapTo(mutableSetOf(), NearbyRoom::id)
        val all = nearby.map { room -> openById[room.id]?.let(room::knowing) ?: room }.map(NearbyRoom::toLobbyRoom) +
            open.filterNot { it.id in nearbyIds }.map(OpenRoom::toLobbyRoom)
        rooms = all.filterNot { it.id in hidden }
        hiddenCount = all.size - rooms.size
    }

    val isEmpty: Boolean get() = rooms.isEmpty()

    fun find(id: String): LobbyRoom? = rooms.find { it.id == id }

    /** @param query words of its title, its name or whose it is, in any case and with or without accents. */
    fun shown(filter: RoomFilter, query: String): List<LobbyRoom> = matching(query).filter(filter::shows)

    /** How many rooms each filter leaves of those that [query] finds. */
    fun counts(query: String): Map<RoomFilter, Int> {
        val found = matching(query)
        return RoomFilter.entries.associateWith { found.count(it::shows) }
    }

    private fun matching(query: String): List<LobbyRoom> {
        val words = query.simplified().split(' ').filter(String::isNotEmpty)
        return if (words.isEmpty()) rooms else rooms.filter { it.matches(words) }
    }
}

/** One with a password only tells what it watches through its servers. */
private fun NearbyRoom.knowing(same: OpenRoom) = copy(
    // Its servers are another way in when the network of this device fails.
    invitation = invitation.knowing(same.servers),
    listing = listing ?: same.listing,
    friend = friend ?: same.friend,
    isAsked = true,
)
