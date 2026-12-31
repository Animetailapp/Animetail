package eu.kanade.tachiyomi.data.watchparty.sync

import eu.kanade.tachiyomi.data.watchparty.room.Participant
import eu.kanade.tachiyomi.data.watchparty.room.PlayerStatus
import eu.kanade.tachiyomi.data.watchparty.room.WatchPartyRoom

/**
 * The one thing to know about a person of the room at a glance.
 *
 * @param isTogether whether they go along with the room. Null when they aren't watching it.
 */
enum class PersonState(val isTogether: Boolean? = null) {
    Disconnected,
    NotWatching,
    WatchingOther,

    /** The host, or someone whose position can't be compared yet. */
    Playing,
    Paused(isTogether = true),
    InSync(isTogether = true),
    Loading(isTogether = false),
    PausedAlone(isTogether = false),
    Behind(isTogether = false),
    Ahead(isTogether = false),
}

/** @param millisBehind see [WatchPartyRoom.millisBehind]. */
fun Participant.state(millisBehind: Long?): PersonState = when {
    !isConnected -> PersonState.Disconnected

    else -> when (status) {
        null, PlayerStatus.NoPlayer -> PersonState.NotWatching

        PlayerStatus.OtherContent -> PersonState.WatchingOther

        PlayerStatus.Loading -> PersonState.Loading

        PlayerStatus.Paused -> PersonState.Paused

        PlayerStatus.PausedAlone -> PersonState.PausedAlone

        PlayerStatus.Playing -> when {
            millisBehind == null -> PersonState.Playing
            millisBehind == 0L -> PersonState.InSync
            millisBehind > 0 -> PersonState.Behind
            else -> PersonState.Ahead
        }
    }
}

/**
 * How many of those who watch with the host don't go along with it.
 *
 * @param states those of everyone else.
 * @return null when nobody watches with it.
 */
fun countApart(states: List<PersonState>): Int? =
    states.mapNotNull(PersonState::isTogether).ifEmpty { null }?.count { isTogether -> !isTogether }

/** First the host and this user, and at the end those who lost the connection. */
fun WatchPartyRoom.peopleInOrder(selfId: String): List<Participant> = participants.sortedBy {
    when {
        it.id == hostId -> 0
        it.id == selfId -> 1
        it.isConnected -> 2
        else -> 3
    }
}
