package eu.kanade.tachiyomi.data.watchparty.open

import eu.kanade.tachiyomi.data.watchparty.connection.RelayedRoom
import eu.kanade.tachiyomi.data.watchparty.connection.RoomKeys
import eu.kanade.tachiyomi.data.watchparty.connection.direct.MeetingPoint
import java.io.Closeable
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/**
 * Keeps in the servers what anyone can see of the room of this device.
 *
 * @param usesPublicServers whether people can also find it, and enter, through them.
 */
internal class ListedRoom(
    private val keys: RoomKeys,
    private val relays: List<RelayedRoom>,
    private val usesPublicServers: Boolean,
) : Closeable {
    // Everything happens in this thread.
    private val worker = Executors.newSingleThreadScheduledExecutor {
        Thread(it, "watch-party-listing").apply { isDaemon = true }
    }
    private var shown: RoomListing? = null
    private var board: MeetingPoint? = null
    private var publishing: ScheduledFuture<*>? = null
    private var publishedAtNanos: Long? = null
    private var areRelaysOutdated = false

    init {
        // Before the servers take it for a room that didn't close well.
        worker.scheduleWithFixedDelay({
            publishSoon(isForRelays = true)
        }, REPEAT_MINUTES, REPEAT_MINUTES, TimeUnit.MINUTES)
    }

    /** @param listing null to hide the room. */
    fun show(listing: RoomListing?) = execute {
        if (listing == null) {
            hide()
            return@execute
        }
        shown = listing
        if (usesPublicServers && board == null) {
            board = RoomBoard.open(
                RoomBoard.HOSTS,
                onMessage = { execute { publishSoon(isForRelays = false) } },
                onReachable = { isReachable -> if (isReachable) execute { publishSoon(isForRelays = false) } },
            )
        }
        publishSoon(isForRelays = true)
    }

    /** Waits a little, as several things often change at once, and anyone can ask as many times as they want. */
    private fun publishSoon(isForRelays: Boolean) {
        if (shown == null) return
        areRelaysOutdated = areRelaysOutdated || isForRelays
        if (publishing?.isDone == false) return
        val sinceLast = publishedAtNanos?.let { TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - it) }
        val wait = maxOf(SETTLE_MILLIS, if (sinceLast == null) 0 else MIN_INTERVAL_MILLIS - sinceLast)
        publishing = worker.schedule(::publish, wait, TimeUnit.MILLISECONDS)
    }

    private fun publish() {
        val text = shown?.signedBy(keys, System.currentTimeMillis())?.toText() ?: return
        publishedAtNanos = System.nanoTime()
        if (areRelaysOutdated) relays.forEach { it.list(text) }
        areRelaysOutdated = false
        board?.pass(RoomBoard.VISITORS, text.toByteArray(), everywhere = true)
    }

    private fun hide() {
        val last = shown ?: return
        shown = null
        publishing?.cancel(false)
        relays.forEach { it.list(null) }
        val gone = RoomListing(name = last.name, host = "", people = 0).signedBy(keys, System.currentTimeMillis())
        board?.pass(RoomBoard.VISITORS, gone.toText().toByteArray(), everywhere = true)
        board?.close()
        board = null
    }

    private fun execute(action: () -> Unit) {
        try {
            worker.execute(action)
        } catch (_: RejectedExecutionException) {
            // Closed
        }
    }

    override fun close() {
        execute(::hide)
        worker.shutdown()
    }

    private companion object {
        const val REPEAT_MINUTES = 5L
        const val SETTLE_MILLIS = 1_500L
        const val MIN_INTERVAL_MILLIS = 10_000L
    }
}
