package eu.kanade.tachiyomi.data.watchparty.connection

import android.content.Context
import android.os.SystemClock
import eu.kanade.tachiyomi.data.watchparty.connection.direct.DirectRoom
import eu.kanade.tachiyomi.data.watchparty.connection.syncplay.SyncplayGuest
import kotlinx.coroutines.runBlocking
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.Closeable
import java.io.IOException

/**
 * Finds the way to the host of a room, and remembers which one worked to come back sooner when it's lost.
 *
 * The internet is only used when the host doesn't answer in this network.
 */
internal class RoomConnector(
    private val context: Context,
    private val accessKey: ByteArray,
    private val userName: () -> String,
) {
    private class Connected(val link: RoomLink, val way: WayIn) : Closeable by link

    /** How this device got in the last time, null until it does. */
    var lastWay: WayIn? = null
        private set

    /**
     * Blocks until the host of [invitation] answers.
     *
     * @throws WrongHostException when another device answers.
     * @throws IOException when it can't connect.
     */
    fun connect(invitation: RoomInvitation): RoomLink {
        val attempts = waysToEnter(invitation, lastWay).map { (way, headStart) ->
            Attempt(headStart) {
                try {
                    Connected(connectThrough(way, invitation), way)
                } catch (e: IOException) {
                    logcat(LogPriority.DEBUG, e) { "A way into the watch party can't be used" }
                    throw e
                }
            }
        }
        if (attempts.isEmpty()) throw IOException("The invitation doesn't say where the host is")
        val connected = firstConnection(attempts)
        lastWay = connected.way
        return connected.link
    }

    private fun connectThrough(way: WayIn, invitation: RoomInvitation): RoomLink {
        val roomId = invitation.roomId
        return when (way) {
            is WayIn.SameNetwork -> connectNearby(invitation)

            is WayIn.Direct -> {
                val key = invitation.online?.key ?: throw IOException("The invitation doesn't let connect directly")
                val (peer, stream) = DirectRoom.connect(context, key)
                RoomClient.join(stream, roomId, accessKey, peer::openStream)
            }

            is WayIn.Through -> when (val server = way.server) {
                is Relay -> joinThrough(RelayStream.open(server, "join/$roomId").toRoomStream(), roomId)
                is PartyServer.Public -> joinThrough(PublicRoom.connect(roomId), roomId)
                is PartyServer.Syncplay -> joinSyncplay(invitation)
            }
        }
    }

    private fun joinThrough(stream: RoomStream, roomId: String) =
        RoomClient.join(stream, roomId, accessKey, openStream = null)

    private fun connectNearby(invitation: RoomInvitation): RoomLink {
        val lan = invitation.lan ?: throw IOException("The host isn't in a network of its own")
        try {
            return RoomClient.connect(lan, invitation.roomId, accessKey)
        } catch (e: IOException) {
            val isOnlyWay = invitation.online == null
            // Another device may have that address in this network.
            val address = if (isOnlyWay || lastWay != null) {
                runBlocking { LanRooms(context).addressOf(invitation.roomId) }
            } else {
                null
            }
            if (address != null && address != lan) return RoomClient.connect(address, invitation.roomId, accessKey)
            if (e is WrongHostException &&
                !isOnlyWay
            ) {
                throw IOException("Another device has the address of the host", e)
            }
            throw e
        }
    }

    private fun joinSyncplay(invitation: RoomInvitation): RoomLink {
        val place = invitation.online?.syncplay ?: throw IOException("The invitation doesn't let in through Syncplay")
        return SyncplayGuest.connect(
            invitation.roomId,
            invitation.name,
            place,
            userName(),
            SystemClock::elapsedRealtime,
        )
    }
}

/**
 * The ways into a room in the order to try them, each with how long the one before has until then: the network of this
 * device, directly, and the servers in the order of the host.
 *
 * Whoever comes back starts with the one they had, and doesn't wait as long for a direct connection.
 *
 * @param lastWay null when entering for the first time.
 */
internal fun waysToEnter(invitation: RoomInvitation, lastWay: WayIn?): List<Pair<WayIn, Long>> {
    val servers = invitation.online?.servers.orEmpty().map { WayIn.Through(it) }
    val ways = buildList {
        if (invitation.lan != null) add(WayIn.SameNetwork)
        if (invitation.online?.key != null) add(WayIn.Direct)
        // Someone who had everything isn't left with the little that Syncplay can do.
        addAll(servers.filter { lastWay == null || it == lastWay || !it.isSyncplay })
    }
    val isBack = lastWay != null
    val ordered = if (lastWay in ways) listOfNotNull(lastWay) + (ways - setOfNotNull(lastWay)) else ways
    return ordered.mapIndexed { index, way ->
        val previous = ordered.getOrNull(index - 1)
        way to when {
            previous == null -> 0L
            previous is WayIn.SameNetwork -> if (isBack) HEAD_START_BACK_MILLIS else HEAD_START_MILLIS
            previous is WayIn.Direct -> if (isBack) DIRECT_HEAD_START_BACK_MILLIS else DIRECT_HEAD_START_MILLIS
            way.isSyncplay -> SYNCPLAY_WAIT_MILLIS
            else -> if (isBack) HEAD_START_BACK_MILLIS else HEAD_START_MILLIS
        }
    }
}

private val WayIn.isSyncplay get() = this is WayIn.Through && server is PartyServer.Syncplay

private const val HEAD_START_MILLIS = 2_500L
private const val HEAD_START_BACK_MILLIS = 1_500L

// Only a direct connection can bring the video of the host, and finding the way takes a while.
private const val DIRECT_HEAD_START_MILLIS = 10_000L
private const val DIRECT_HEAD_START_BACK_MILLIS = 4_000L
private const val SYNCPLAY_WAIT_MILLIS = 10_000L
