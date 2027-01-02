package eu.kanade.tachiyomi.data.watchparty.connection.direct

import android.content.Context
import eu.kanade.tachiyomi.data.watchparty.connection.OnlineAccess
import eu.kanade.tachiyomi.data.watchparty.connection.RoomStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.Closeable
import java.io.IOException
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.concurrent.thread

/**
 * What two devices tell each other to connect. The guest chooses [session], where it waits for the answer.
 *
 * @param address null when it couldn't be found out.
 */
@Serializable
private data class Greeting(val session: String, val description: String, val address: PublicAddress? = null)

private const val HOST_INBOX = "host"

/**
 * Lets people of other networks into a room by connecting directly to the device of its host.
 *
 * @param key only those with an invitation have it, see [OnlineAccess.key].
 * @param onGuest receives each stream they open, in a thread of its own.
 * @param onReachable tells whether they can get in right now.
 */
internal class DirectRoom(
    private val context: Context,
    key: String,
    private val onGuest: (RoomStream) -> Unit,
    onReachable: (Boolean) -> Unit,
) : Closeable {
    private val meetingPoint = MeetingPoint(key, HOST_INBOX, ::onGreeting, onReachable)
    private val answering = Semaphore(MAX_ANSWERING)

    fun start() = meetingPoint.open()

    private fun onGreeting(message: ByteArray) {
        // The answer to one that says it's the host would come back here as another greeting.
        val greeting = message.toGreeting()?.takeIf { it.session != HOST_INBOX } ?: return
        if (!answering.tryAcquire()) return
        thread(name = "watch-party-greeting", isDaemon = true) {
            try {
                answer(greeting)
            } catch (e: IOException) {
                logcat(LogPriority.DEBUG, e) { "Someone couldn't connect directly to the watch party" }
            } finally {
                answering.release()
            }
        }
    }

    private fun answer(greeting: Greeting) {
        val arrived = CompletableFuture<Unit>()
        val portSearch = greeting.address?.let { PortSearch.prepare(DirectPeer.ADDRESS_SERVERS) }
        val ownAddress = portSearch?.ownAddress
        val peer = DirectPeer(context, portSearch?.takeIfUseful(greeting)) {
            arrived.complete(Unit)
            onGuest(it)
        }
        try {
            val answer = Greeting(greeting.session, peer.answer(greeting.description), ownAddress)
            meetingPoint.leave(greeting.session, answer.toBytes())
            arrived.get(ARRIVAL_SECONDS, TimeUnit.SECONDS)
        } catch (e: IOException) {
            peer.close()
            throw e
        } catch (_: TimeoutException) {
            peer.close()
        }
    }

    override fun close() = meetingPoint.close()

    companion object {
        private const val MAX_ANSWERING = 8
        private const val MAX_PORT = 65_535
        private const val ARRIVAL_SECONDS = 30L
        private const val ANSWER_SECONDS = 20L

        /**
         * Connects to the device of the host that shared [key], wherever it is.
         *
         * @return the connection and its first stream, already open.
         * @throws NoDirectConnectionException when the host answers but the networks don't allow it.
         * @throws IOException when the host doesn't answer.
         */
        fun connect(context: Context, key: String): Pair<DirectPeer, RoomStream> {
            val session = UUID.randomUUID().toString()
            val answered = CompletableFuture<Greeting>()
            val portSearch = PortSearch.prepare(DirectPeer.ADDRESS_SERVERS)
            val peer = DirectPeer(context, portSearch)
            try {
                val stream = peer.newStream()
                MeetingPoint(key, session, { it.toGreeting()?.let(answered::complete) }).use { meetingPoint ->
                    meetingPoint.open()
                    meetingPoint.leave(HOST_INBOX, Greeting(session, peer.offer(), portSearch?.ownAddress).toBytes())
                    val answer = answered.get(ANSWER_SECONDS, TimeUnit.SECONDS)
                    portSearch?.takeIfUseful(answer)
                    peer.complete(answer.description)
                }
                stream.awaitOpen()
                return peer to stream.toRoomStream()
            } catch (e: IOException) {
                peer.close()
                throw e
            } catch (e: TimeoutException) {
                peer.close()
                throw IOException("The host doesn't answer", e)
            } catch (e: InterruptedException) {
                peer.close()
                throw e
            }
        }

        /** Starts searching right away, as the other device does it at the same time. */
        private fun PortSearch.takeIfUseful(greeting: Greeting): PortSearch? {
            val other = greeting.address
            if (other == null || other.port !in 1..MAX_PORT || !isUsefulFor(other)) {
                close()
                return null
            }
            start(other, greeting.session)
            return this
        }

        private fun Greeting.toBytes() = Json.encodeToString(this).toByteArray()

        private fun ByteArray.toGreeting(): Greeting? = try {
            Json.decodeFromString<Greeting>(decodeToString())
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
