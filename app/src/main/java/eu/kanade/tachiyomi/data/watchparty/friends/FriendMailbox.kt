package eu.kanade.tachiyomi.data.watchparty.friends

import android.os.SystemClock
import eu.kanade.tachiyomi.data.watchparty.connection.RoomInvitation
import eu.kanade.tachiyomi.data.watchparty.connection.direct.MeetingPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.isActive

/**
 * Takes invitations between friends through the public servers, which keep nothing: they only arrive while both devices
 * are connected, so they are repeated for a while.
 */
internal class FriendMailbox(private val friends: Friends) {
    /** Those that are still being sent to this user, for as long as it's collected. */
    fun received(): Flow<List<FriendInvitation>> = channelFlow {
        val ownKey = friends.ownKey()
        val arrived = linkedMapOf<String, Pair<FriendInvitation, Long>>()

        fun update(received: FriendInvitation? = null) = synchronized(arrived) {
            val now = SystemClock.elapsedRealtime()
            if (received != null) arrived[received.invitation.roomId] = received to now
            arrived.values.removeAll { (_, atMillis) -> now - atMillis > FORGET_MILLIS }
            trySend(arrived.values.map { it.first })
        }

        val mailbox = MeetingPoint(
            secret = secretOf(ownKey),
            inbox = INBOX,
            onMessage = { sealed ->
                FriendLetter.read(sealed, ownKey, friends.all(), System.currentTimeMillis())?.let(::update)
            },
            isOnlyLive = true,
        )
        mailbox.use {
            it.open()
            while (isActive) {
                update()
                delay(REPEAT_MILLIS)
            }
        }
    }

    /**
     * Repeats an invitation until [friend] can't be expected to answer any more.
     *
     * @param invitation the one of that moment, null while the room can't be entered yet.
     */
    suspend fun send(friend: Friend, invitation: () -> RoomInvitation?) {
        MeetingPoint(secretOf(friend.key), inbox = SENDERS, onMessage = {}).use {
            it.open()
            repeat(REPEATS) { _ ->
                invitation()?.let { current ->
                    val letter = FriendLetter.write(current, friends.ownKey(), friend.key, System.currentTimeMillis())
                    it.pass(INBOX, letter, everywhere = true)
                }
                delay(REPEAT_MILLIS)
            }
        }
    }

    private companion object {
        const val INBOX = "invitations"
        const val SENDERS = "senders"
        const val REPEAT_MILLIS = 8_000L
        const val REPEATS = 75
        const val FORGET_MILLIS = 30_000L

        // Only the friends of a user can find where to write to them.
        fun secretOf(key: String) = "friend $key"
    }
}
