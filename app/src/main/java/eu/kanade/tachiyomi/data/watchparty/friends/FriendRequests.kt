package eu.kanade.tachiyomi.data.watchparty.friends

/**
 * Who wants to be friends in a room, by the id of each participant. Two people are friends once both gave their key.
 *
 * @param asked those this user gave its key to.
 * @param received the keys of those waiting for an answer.
 * @param accepted those who are friends since they met in this room.
 * @param refused those who can't ask again.
 */
data class FriendRequests(
    val asked: Set<String> = emptySet(),
    val received: Map<String, String> = emptyMap(),
    val accepted: Set<String> = emptySet(),
    val refused: Set<String> = emptySet(),
) {
    /** This user wants to be friends with [participantId], asking or answering. */
    fun ask(participantId: String): FriendRequests =
        if (participantId in received) {
            copy(received = received - participantId, accepted = accepted + participantId)
        } else {
            copy(asked = asked + participantId, refused = refused - participantId)
        }

    /** [participantId] wants to be friends. */
    fun receive(participantId: String, key: String): FriendRequests = when {
        !FriendKey.isValid(key) || participantId in accepted || participantId in refused -> this
        participantId in asked -> copy(asked = asked - participantId, accepted = accepted + participantId)
        else -> copy(received = received + (participantId to key))
    }

    fun refuse(participantId: String) =
        copy(received = received - participantId, refused = refused + participantId)

    /** They are no longer friends, and either can ask again. */
    fun forget(participantId: String) = copy(asked = asked - participantId, accepted = accepted - participantId)
}
