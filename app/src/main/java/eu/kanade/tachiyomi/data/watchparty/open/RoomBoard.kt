package eu.kanade.tachiyomi.data.watchparty.open

import eu.kanade.tachiyomi.data.watchparty.connection.direct.MeetingPoint

/**
 * Where hosts and whoever looks for rooms meet in the public servers. The hosts answer when somebody asks, as what the
 * servers still keep may be of a room that already closed.
 */
internal object RoomBoard {
    const val HOSTS = "hosts"
    const val VISITORS = "visitors"
    val QUESTION = "rooms?".toByteArray()

    /** Everybody knows the name of the board, as anyone can look at it. */
    private const val NAME = "open rooms"

    fun open(inbox: String, onMessage: (ByteArray) -> Unit, onReachable: (Boolean) -> Unit = {}): MeetingPoint =
        MeetingPoint(NAME, inbox, onMessage, onReachable, isOnlyLive = true).also(MeetingPoint::open)
}
