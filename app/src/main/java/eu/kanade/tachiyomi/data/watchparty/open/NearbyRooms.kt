package eu.kanade.tachiyomi.data.watchparty.open

import eu.kanade.tachiyomi.data.watchparty.connection.RoomClient
import eu.kanade.tachiyomi.data.watchparty.connection.RoomInvitation
import eu.kanade.tachiyomi.data.watchparty.connection.SecureChannel
import eu.kanade.tachiyomi.data.watchparty.friends.Friend
import eu.kanade.tachiyomi.data.watchparty.room.HostMessage
import eu.kanade.tachiyomi.data.watchparty.room.ParticipantMessage
import eu.kanade.tachiyomi.data.watchparty.room.PlannedAnime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.seconds

/**
 * A room of the same network.
 *
 * @param listing what its host tells before entering, null until it answers or when it needs a password.
 * @param anime what it watches, to look for its cover.
 * @param isPlaying null when it isn't known.
 * @param isAsked whether there is no more to wait for when it has no [listing].
 */
data class NearbyRoom(
    val invitation: RoomInvitation,
    val listing: RoomListing? = null,
    val anime: PlannedAnime? = null,
    val isPlaying: Boolean? = null,
    val friend: Friend? = null,
    val isAsked: Boolean = true,
) {
    val id: String get() = invitation.roomId
}

/**
 * Asks each room what it's watching, again and again, straight to the device of its host.
 *
 * @param known what each room said the last time, by its id. Kept by the caller, it's shown at once the next time.
 */
internal fun Flow<RoomSearch<RoomInvitation>>.withDetails(
    known: MutableMap<String, HostMessage.Glimpse> = ConcurrentHashMap(),
    look: suspend (RoomInvitation) -> HostMessage.Glimpse? = ::lookInto,
): Flow<RoomSearch<NearbyRoom>> = channelFlow {
    val latest = MutableStateFlow(RoomSearch<RoomInvitation>())
    val asked = ConcurrentHashMap.newKeySet<String>()
    val publishing = Mutex()

    // One at a time, so that an older list never arrives after a newer one.
    suspend fun publish() = publishing.withLock {
        val search = latest.value
        val rooms = search.rooms.map { room ->
            val glimpse = known[room.roomId]
            val isAsked = room.needsPassword || room.roomId in asked
            NearbyRoom(room, glimpse?.listing, glimpse?.anime, glimpse?.isPlaying, isAsked = isAsked)
        }
        send(RoomSearch(rooms, search.isSearching))
    }

    suspend fun follow(room: RoomInvitation) {
        var failures = 0
        while (true) {
            val glimpse = look(room)
            if (glimpse != null) {
                failures = 0
                known[room.roomId] = glimpse
            } else if (++failures >= FAILURES_TO_FORGET) {
                known -= room.roomId
            }
            // The first failure is often a passing one, so the room isn't shown as empty yet.
            if (glimpse != null || failures > 1) asked += room.roomId
            publish()
            delay(if (failures in 1..<FAILURES_TO_FORGET) RETRY_INTERVAL else LOOK_INTERVAL)
        }
    }

    val following = mutableMapOf<RoomInvitation, Job>()
    collect { search ->
        latest.value = search
        (following.keys - search.rooms.toSet()).forEach { following.remove(it)?.cancel() }
        search.rooms.forEach { room -> following.getOrPut(room) { launch { follow(room) } } }
        publish()
    }
}

/** Null when the room doesn't tell it, or is of a version that can't. */
private suspend fun lookInto(room: RoomInvitation): HostMessage.Glimpse? {
    // Without the password it would only be one more wrong try.
    val address = room.lan?.takeIf { !room.needsPassword } ?: return null
    return runInterruptible(Dispatchers.IO) {
        try {
            val accessKey = SecureChannel.accessKey("", room.roomId)
            RoomClient.connect(address, room.roomId, accessKey, LOOK_TIMEOUT_MILLIS).use {
                it.send(ParticipantMessage.Look)
                (it.receive() as? HostMessage.Glimpse)?.takeIf { glimpse -> glimpse.listing.hasValidTexts() }
            }
        } catch (e: IOException) {
            room.logcat(LogPriority.DEBUG, e) { "A nearby room doesn't say what it watches" }
            null
        }
    }
}

private val LOOK_INTERVAL = 10.seconds
private val RETRY_INTERVAL = 2.seconds
private const val FAILURES_TO_FORGET = 3
private const val LOOK_TIMEOUT_MILLIS = 3_000
