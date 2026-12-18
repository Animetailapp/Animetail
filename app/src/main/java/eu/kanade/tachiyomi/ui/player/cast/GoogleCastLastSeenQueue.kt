package eu.kanade.tachiyomi.ui.player.cast

import com.google.android.gms.cast.MediaQueueItem
import com.google.android.gms.cast.framework.media.RemoteMediaClient

/**
 * The queue a Google Cast session was last seen playing. The framework detaches the media client
 * before onSessionEnded, so a dropped session can only be resumed from what was seen while it was
 * still connected, starting from the moment it connected rather than from its first status update.
 *
 * @param fallbackItems the queue to keep when the receiver hasn't described its own yet.
 */
class GoogleCastLastSeenQueue(private val fallbackItems: () -> List<MediaQueueItem>) {

    private var lastSeen: GoogleCastStoppedQueue.Stopped? = null

    /** Records what [client] is playing now; nothing, when it has no media. */
    fun see(client: RemoteMediaClient) {
        lastSeen = snapshotOf(client)
    }

    fun updatePosition(positionMs: Long) {
        lastSeen = lastSeen?.copy(positionMs = positionMs)
    }

    /** The queue to resume after a dropped session, read from [endedClient] while it still has media. */
    fun forDroppedSession(endedClient: RemoteMediaClient?): GoogleCastStoppedQueue.Stopped? =
        endedClient?.let(::snapshotOf) ?: lastSeen

    fun clear() {
        lastSeen = null
    }

    private fun snapshotOf(client: RemoteMediaClient): GoogleCastStoppedQueue.Stopped? {
        val items = GoogleCastQueueTracker.items(client).ifEmpty { fallbackItems() }
        return GoogleCastStoppedQueue.snapshot(client, client.approximateStreamPosition, items)
    }
}
