package eu.kanade.tachiyomi.data.watchparty.friends

import kotlinx.serialization.Serializable
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Someone who agreed to have their rooms told apart from the others.
 *
 * @param key only they and their friends know it, see [FriendKey].
 */
@Serializable
data class Friend(val key: String, val name: String)

/**
 * What a user gives to their friends. Their rooms carry a mark made with it, which is another one in each room, so
 * nobody else can tell that two rooms are of the same person.
 *
 * It's a single one for all of them, so a friend of both can pass for one of the two before the other. A key for each
 * pair would avoid it, but then nobody could be recognized in the rooms of others.
 */
object FriendKey {
    private const val BYTES = 16

    fun new(): String = ByteArray(BYTES).also(SecureRandom()::nextBytes).toByteString().base64()

    fun isValid(key: String): Boolean = key.decodeBase64()?.size == BYTES

    /** It only works for that room, so it's of no use in the one of somebody else. */
    fun mark(key: String, roomId: String): String =
        roomId.encodeUtf8().hmacSha256(key.encodeUtf8()).substring(0, BYTES).base64()

    /**
     * What everybody in the room sees of a person, for their friends to recognize them. It isn't [mark], which lets
     * friends in, and it's of no use for someone with another id.
     */
    fun personMark(key: String, roomId: String, participantId: String): String = mark(key, "$roomId|$participantId")
}

/** Whether [mark] is the one of any of them in that room. */
fun List<Friend>.isMarkOfAny(mark: String, roomId: String): Boolean = any {
    MessageDigest.isEqual(FriendKey.mark(it.key, roomId).toByteArray(), mark.toByteArray())
}

/** Whether [personMark] is the one of any of them, see [FriendKey.personMark]. */
fun List<Friend>.isPersonMarkOfAny(personMark: String, roomId: String, participantId: String): Boolean =
    any { FriendKey.personMark(it.key, roomId, participantId) == personMark }

/** The friends of this user, and what makes this user recognizable to them. */
interface Friends {
    fun ownKey(): String
    fun all(): List<Friend>
    fun add(friend: Friend)
    fun remove(friend: Friend)
}
