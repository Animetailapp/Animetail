package eu.kanade.tachiyomi.data.watchparty.open

import eu.kanade.tachiyomi.data.watchparty.friends.Friend
import eu.kanade.tachiyomi.data.watchparty.friends.FriendKey
import java.text.Normalizer

enum class RoomFilter {
    All,
    Nearby,
    Friends,
    WithPlaces,
    Watching,
    WithoutPassword,
    ;

    internal fun shows(room: LobbyRoom): Boolean = when (this) {
        All -> true
        Nearby -> room.isNearby
        Friends -> room.friend != null
        WithPlaces -> room.listing?.isFull == false
        Watching -> room.listing?.episode != null
        WithoutPassword -> !room.needsPassword
    }
}

/** Tells which rooms are of [friends], and puts them first. */
fun List<OpenRoom>.withFriends(friends: List<Friend>): List<OpenRoom> =
    map { it.copy(friend = it.listing.hostIn(friends, it.id)) }.sortedBy { it.friend == null }

/** Null when the host of the room isn't one of [friends]. */
internal fun RoomListing.hostIn(friends: List<Friend>, roomId: String): Friend? {
    val mark = mark ?: return null
    return friends.find { FriendKey.mark(it.key, roomId) == mark }
}

internal fun String.simplified() = Normalizer.normalize(this, Normalizer.Form.NFD).replace(ACCENTS, "").lowercase()

private val ACCENTS = Regex("\\p{Mn}+")
