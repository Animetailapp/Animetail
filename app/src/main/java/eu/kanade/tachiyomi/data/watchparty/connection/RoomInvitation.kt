package eu.kanade.tachiyomi.data.watchparty.connection

import eu.kanade.tachiyomi.data.watchparty.connection.syncplay.SyncplayPlace
import java.security.SecureRandom

/**
 * Where a room is and how to recognize its host. It says that a password is needed, but never which one.
 *
 * @param roomId the hash of the key of the host, which has to prove that it has it, see [RoomKeys].
 * @param lan where the host was in its network when it was made, null when it wasn't in one. Only a hint of where to look.
 * @param online how the devices of other networks enter, null when only those of the same can.
 * @param ticket lets in without the host's approval. Only invitations have it, not the rooms found in the network.
 */
data class RoomInvitation(
    val roomId: String,
    val name: String,
    val lan: LanAddress?,
    val needsPassword: Boolean,
    val ticket: String? = null,
    val online: OnlineAccess? = null,
) {
    /** Whether it's of no use out of the network of the host. */
    val isOnlyNearby: Boolean get() = online == null || (online.key == null && online.servers.isEmpty())

    /**
     * The same one with the servers the room is in now, as whoever found it in their network doesn't know any.
     *
     * @param servers those the host said, which may not include the ones it had when it was made.
     */
    fun knowing(servers: List<PartyServer>): RoomInvitation {
        if (servers.isEmpty()) return this
        return copy(online = OnlineAccess(servers, online?.key))
    }

    companion object {
        /** What others write as the name of a room, fit to be shown. */
        fun cleanedName(name: String) = name.filterNot(Char::isISOControl).take(MAX_NAME_LENGTH)

        private const val MAX_NAME_LENGTH = 40
    }
}

/**
 * How the devices of other networks reach the one of the host.
 *
 * @param servers those to go through when they can't connect directly, in the order to try them.
 * @param key only invitations have it. Without it nobody can connect directly, which lets each device know the address
 * of the other, nor find the room in Syncplay.
 */
data class OnlineAccess(val servers: List<PartyServer> = emptyList(), val key: String? = null) {
    /** Where the room is in Syncplay, null when it isn't there. */
    val syncplay: SyncplayPlace? get() = key?.takeIf { PartyServer.Syncplay in servers }?.let(SyncplayPlace::of)

    companion object {
        private const val KEY_BYTES = 16

        fun newKey(): String =
            ByteArray(KEY_BYTES).also(SecureRandom()::nextBytes).joinToString("") { "%02x".format(it) }
    }
}

data class LanAddress(val host: String, val port: Int)
