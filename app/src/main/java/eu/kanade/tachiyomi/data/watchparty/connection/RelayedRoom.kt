package eu.kanade.tachiyomi.data.watchparty.connection

import logcat.LogPriority
import okhttp3.Headers.Companion.headersOf
import tachiyomi.core.common.util.system.logcat
import java.io.Closeable
import java.io.IOException
import java.security.SecureRandom
import kotlin.concurrent.thread

/**
 * Lets people of other networks reach a room, through the relay at [server].
 *
 * @param secret without it, anyone invited could take the place of the host in the relay. The same one gives it back.
 * @param onGuest receives the connection of each one, in its own thread.
 * @param onReachable tells whether they can get in right now.
 */
internal class RelayedRoom(
    private val server: Relay,
    private val roomId: String,
    private val secret: String,
    private val onGuest: (RoomStream) -> Unit,
    private val onReachable: (Boolean) -> Unit,
) : Closeable {
    @Volatile
    private var control: RelayStream? = null

    @Volatile
    private var listing: String? = null
    private val worker = thread(name = "watch-party-relay", isDaemon = true, start = false) { run() }

    fun start() = worker.start()

    private fun run() {
        var failures = 0
        try {
            while (!worker.isInterrupted) {
                try {
                    val connected = RelayStream.open(server, "host/$roomId", headersOf("X-Room-Secret", secret))
                    control = connected
                    while (true) {
                        val notice = connected.nextNotice() ?: break
                        if (notice == READY) {
                            failures = 0
                            onReachable(true)
                            // It may have been hidden while the connection was lost, so that is told too.
                            tellListing(connected)
                        } else {
                            accept(notice.substringAfter("$GUEST ", ""))
                        }
                    }
                } catch (e: IOException) {
                    logcat(LogPriority.DEBUG, e) { "The relay of the watch party can't be reached" }
                }
                onReachable(false)
                Thread.sleep(RETRY_MILLIS[minOf(failures++, RETRY_MILLIS.lastIndex)])
            }
        } catch (_: InterruptedException) {
            // Closed
        } finally {
            control?.close()
        }
    }

    private fun accept(pairing: String) {
        if (pairing.isEmpty()) return
        thread(name = "watch-party-relayed", isDaemon = true) {
            try {
                onGuest(RelayStream.open(server, "accept/$roomId/$pairing").toRoomStream())
            } catch (e: IOException) {
                logcat(LogPriority.DEBUG, e) { "Someone couldn't get in through the relay" }
            }
        }
    }

    /** @param listing what anyone can see of the room in the server, null to hide it. */
    fun list(listing: String?) {
        if (listing == null && this.listing == null) return
        this.listing = listing
        control?.let(::tellListing)
    }

    private fun tellListing(connected: RelayStream) =
        connected.tell(listing?.let { "$LIST $it" } ?: LIST)

    override fun close() = worker.interrupt()

    companion object {
        fun newSecret(): String =
            ByteArray(SECRET_BYTES).also(SecureRandom()::nextBytes).joinToString("") { "%02x".format(it) }

        private const val READY = "ready"
        private const val GUEST = "guest"
        private const val LIST = "list"
        private const val SECRET_BYTES = 32
        private val RETRY_MILLIS = longArrayOf(1_000, 2_000, 5_000, 10_000, 20_000)
    }
}
