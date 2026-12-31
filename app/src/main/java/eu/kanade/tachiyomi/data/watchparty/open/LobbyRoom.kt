package eu.kanade.tachiyomi.data.watchparty.open

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.data.watchparty.connection.PartyServer
import eu.kanade.tachiyomi.data.watchparty.connection.RoomInvitation
import eu.kanade.tachiyomi.data.watchparty.friends.Friend
import eu.kanade.tachiyomi.data.watchparty.room.PlannedAnime

/**
 * What is known of a room before entering.
 *
 * @param listing null when the room doesn't tell more than its name.
 * @param anime to look for its cover.
 * @param isPlaying null when it isn't known.
 * @param isAsking whether it may still tell more.
 */
@Immutable
data class LobbyRoom(
    val invitation: RoomInvitation,
    val listing: RoomListing?,
    val anime: PlannedAnime?,
    val isPlaying: Boolean?,
    val friend: Friend?,
    val isNearby: Boolean,
    val isAsking: Boolean = false,
) {
    val id: String get() = invitation.roomId
    val name: String get() = invitation.name
    val needsPassword: Boolean get() = invitation.needsPassword
    val servers: List<PartyServer> get() = invitation.online?.servers.orEmpty()
    val isFull: Boolean get() = listing?.isFull == true
    val title: String get() = listing?.title ?: name
    val host: String? get() = listing?.host?.ifEmpty { null }

    /** Its name when the title takes its place, and its host when the name doesn't say it. */
    val owner: String? get() =
        listOfNotNull(name.takeIf { listing?.title != null }, host?.takeIf { it !in name })
            .joinToString(" · ").ifEmpty { null }

    private val searchText by lazy {
        listOfNotNull(listing?.title, name, host, friend?.name).joinToString(" ").simplified()
    }

    /** @param words already [simplified]. */
    internal fun matches(words: List<String>) = words.all { it in searchText }
}

internal fun NearbyRoom.toLobbyRoom() = LobbyRoom(
    invitation = invitation,
    listing = listing,
    anime = anime ?: listing?.plannedAnime(),
    isPlaying = isPlaying,
    friend = friend,
    isNearby = true,
    isAsking = listing == null && !isAsked,
)

internal fun OpenRoom.toLobbyRoom() = LobbyRoom(
    invitation = toInvitation(),
    listing = listing,
    anime = listing.plannedAnime(),
    isPlaying = null,
    friend = friend,
    isNearby = false,
)
