package eu.kanade.tachiyomi.data.watchparty.connection

import eu.kanade.tachiyomi.data.watchparty.room.HostMessage
import eu.kanade.tachiyomi.data.watchparty.room.ParticipantMessage
import java.io.Closeable

/** A participant's end of a room. */
interface RoomLink : Closeable {
    /** Opens more connections to the host, for its video. Null when a server is in between. */
    val openStream: (() -> RoomStream)?

    /** Whether no server is in between. Those have a limit of messages a day. */
    val isDirect: Boolean get() = openStream != null

    fun send(message: ParticipantMessage)

    /** Waits for the next message of the host. */
    fun receive(): HostMessage
}
