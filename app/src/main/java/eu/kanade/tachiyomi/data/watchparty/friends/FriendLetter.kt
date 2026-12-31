package eu.kanade.tachiyomi.data.watchparty.friends

import eu.kanade.tachiyomi.data.watchparty.connection.InvitationLink
import eu.kanade.tachiyomi.data.watchparty.connection.RoomInvitation
import eu.kanade.tachiyomi.data.watchparty.connection.direct.Envelope
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.math.abs

/** A [friend] of this user wants them in their room. */
data class FriendInvitation(val friend: Friend, val invitation: RoomInvitation)

/**
 * An invitation from a user to one of their friends, closed with what only the friends of both know.
 *
 * @param mark tells which of the two wrote it, see [FriendKey.mark].
 */
@Serializable
internal class FriendLetter private constructor(
    private val link: String,
    private val mark: String,
    private val atMillis: Long,
) {
    companion object {
        /** The clocks of two devices are rarely the same, and an old one is of a room that may be closed. */
        private const val MAX_AGE_MILLIS = 600_000L

        fun write(invitation: RoomInvitation, ownKey: String, friendKey: String, nowMillis: Long): ByteArray {
            val mark = FriendKey.mark(ownKey, invitation.roomId)
            val letter = FriendLetter(InvitationLink.of(invitation), mark, nowMillis)
            return envelope(ownKey, friendKey).seal(Json.encodeToString(serializer(), letter).toByteArray())
        }

        /** @return null when none of [friends] wrote it for the user of [ownKey]. */
        fun read(sealed: ByteArray, ownKey: String, friends: List<Friend>, nowMillis: Long): FriendInvitation? =
            friends.firstNotNullOfOrNull { friend ->
                envelope(ownKey, friend.key).open(sealed)?.let { it.toLetter()?.from(friend, nowMillis) }
            }

        private fun FriendLetter.from(friend: Friend, nowMillis: Long): FriendInvitation? {
            val invitation = InvitationLink.find(link) ?: return null
            val isTheirs = listOf(friend).isMarkOfAny(mark, invitation.roomId)
            if (!isTheirs || abs(nowMillis - atMillis) > MAX_AGE_MILLIS) return null
            return FriendInvitation(friend, invitation)
        }

        private fun ByteArray.toLetter(): FriendLetter? = try {
            Json.decodeFromString(serializer(), decodeToString())
        } catch (_: SerializationException) {
            null
        }

        private fun envelope(oneKey: String, otherKey: String) =
            Envelope(listOf(oneKey, otherKey).sorted().joinToString(" ", prefix = "friends "))
    }
}
