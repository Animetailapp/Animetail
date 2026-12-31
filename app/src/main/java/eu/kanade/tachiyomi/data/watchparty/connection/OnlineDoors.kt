package eu.kanade.tachiyomi.data.watchparty.connection

import android.content.Context
import eu.kanade.tachiyomi.data.watchparty.connection.direct.DirectRoom
import eu.kanade.tachiyomi.data.watchparty.connection.syncplay.SyncplayPlace
import eu.kanade.tachiyomi.data.watchparty.open.ListedRoom
import eu.kanade.tachiyomi.data.watchparty.open.RoomListing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.Closeable

/**
 * The ways into a room for people of other networks. All of them are open at once, as each guest may need another.
 *
 * It's only used from the thread of [scope].
 *
 * @param openSyncplay puts the room in Syncplay, and tells whether it's there.
 * @param onReachable tells whether anyone can get in right now.
 */
internal class OnlineDoors(
    private val context: Context,
    private val keys: RoomKeys,
    private val scope: CoroutineScope,
    private val serve: (RoomStream, WayIn) -> Unit,
    private val openSyncplay: (SyncplayPlace, onReachable: (Boolean) -> Unit) -> Closeable,
    private val onReachable: (Boolean) -> Unit,
) : Closeable {
    // The same until the room ends, as those who lose the connection come back with it.
    private val key = OnlineAccess.newKey()

    // A relay keeps the place of the room for whoever has its secret, also when it's turned off and on again.
    private val relaySecrets = mutableMapOf<Relay, String>()
    private var direct: Door? = null
    private val doors = mutableMapOf<PartyServer, Door>()
    private var listedRoom: ListedRoom? = null
    private var listing: RoomListing? = null

    /** What the invitations have to say, null while the room is only for its network. */
    var access: OnlineAccess? = null
        private set

    /** Whether the room is in a server that can show it to anyone. */
    val canBeListed: Boolean get() = listedRoom != null

    /** @param servers the only ones to use from now on, null to stop letting people of other networks in. */
    fun use(servers: List<PartyServer>?) {
        val wanted = servers.orEmpty()
        val changed = (doors.keys - wanted.toSet()) + (wanted - doors.keys)
        access = servers?.let { OnlineAccess(it, key) }
        val changesListing = changed.any { it.canList }
        // It takes the room out of the servers that are about to be closed.
        if (changesListing) listedRoom?.close()
        changed.forEach { server -> doors.remove(server)?.close() }
        if (servers == null) {
            direct?.close()
            direct = null
        } else if (direct == null) {
            direct =
                Door { DirectRoom(context, key, { stream -> serve(stream, WayIn.Direct) }, it).also(DirectRoom::start) }
        }
        (wanted - doors.keys).forEach { server -> doors[server] = Door { open(server, it) } }
        if (changesListing) listAgain()
        tellReachable()
    }

    /** @param listing what anyone can see of the room, null to hide it. */
    fun show(listing: RoomListing?) {
        this.listing = listing
        listedRoom?.show(listing)
    }

    private fun listAgain() {
        val relays = doors.values.mapNotNull { it.way as? RelayedRoom }
        val isPublic = PartyServer.Public in doors
        listedRoom = if (relays.isEmpty() && !isPublic) null else ListedRoom(keys, relays, isPublic)
        listing?.let { listedRoom?.show(it) }
    }

    private fun open(server: PartyServer, onReachable: (Boolean) -> Unit): Closeable = when (server) {
        is Relay -> RelayedRoom(
            server = server,
            roomId = keys.roomId,
            secret = relaySecrets.getOrPut(server, RelayedRoom::newSecret),
            onGuest = { serve(it, WayIn.Through(server)) },
            onReachable = onReachable,
        ).also(RelayedRoom::start)

        is PartyServer.Public -> PublicRoom(keys.roomId, {
            serve(it, WayIn.Through(server))
        }, onReachable).also(PublicRoom::start)

        is PartyServer.Syncplay -> openSyncplay(SyncplayPlace.of(key), onReachable)
    }

    private val PartyServer.canList get() = this is Relay || this is PartyServer.Public

    private fun tellReachable() = onReachable(direct?.isReachable == true || doors.values.any(Door::isReachable))

    override fun close() {
        listedRoom?.close()
        doors.values.forEach(Closeable::close)
        direct?.close()
    }

    /** One that was closed may still tell something, which no longer counts. */
    private inner class Door(open: (onReachable: (Boolean) -> Unit) -> Closeable) : Closeable {
        var isReachable = false
            private set
        private var isClosed = false
        val way = open { isReachable ->
            scope.launch {
                if (!isClosed) {
                    this@Door.isReachable = isReachable
                    tellReachable()
                }
            }
        }

        override fun close() {
            isClosed = true
            way.close()
        }
    }
}
