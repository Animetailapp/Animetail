package eu.kanade.tachiyomi.data.watchparty.connection

import eu.kanade.tachiyomi.data.watchparty.connection.direct.MeetingPoint
import java.io.Closeable
import java.io.IOException
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

/**
 * Lets people of other networks reach a room through public servers, see [MeetingPoint].
 *
 * Each guest chooses a session, which goes before every packet for the host.
 *
 * @param onGuest receives the connection of each one, in its own thread.
 * @param onReachable tells whether they can get in right now.
 */
internal class PublicRoom(
    roomId: String,
    private val onGuest: (RoomStream) -> Unit,
    onReachable: (Boolean) -> Unit,
) : Closeable {
    private val meetingPoint = MeetingPoint(secret(roomId), HOST_INBOX, ::onPacket, onReachable)
    private val guests = ConcurrentHashMap<String, PacketStream>()

    /** Packets that were on their way would open their session again. */
    private val ended = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var isClosing = false

    fun start() = meetingPoint.open()

    private fun onPacket(message: ByteArray) {
        if (message.size <= SESSION_BYTES) return
        val session = message.copyOf(SESSION_BYTES).toHexString()
        if (session in ended) return
        val stream = guests[session] ?: open(session) ?: return
        stream.receive(message.copyOfRange(SESSION_BYTES, message.size))
    }

    @Synchronized
    private fun open(session: String): PacketStream? {
        guests[session]?.let { return it }
        if (isClosing || guests.size >= MAX_GUESTS) return null
        val stream = PacketStream(
            send = { packet, isRepeated -> meetingPoint.pass(session, packet, isRepeated) },
            onClosed = {
                ended += session
                guests -= session
            },
        )
        guests[session] = stream
        thread(name = "watch-party-public", isDaemon = true) { onGuest(stream.toRoomStream()) }
        return stream
    }

    /** The guests still have to be told that the room is closed. */
    override fun close() {
        isClosing = true
        thread(name = "watch-party-public-end", isDaemon = true) {
            Thread.sleep(FAREWELL_MILLIS)
            guests.values.forEach(PacketStream::close)
            meetingPoint.close()
        }
    }

    companion object {
        private const val HOST_INBOX = "host"
        private const val SESSION_BYTES = 16
        private const val FAREWELL_MILLIS = 6_000L
        private const val MAX_GUESTS = 40

        // Apart from the messages to connect directly, which are of the same room.
        private fun secret(roomId: String) = "public $roomId"

        /**
         * Blocks until the host of [roomId] answers.
         *
         * @throws IOException when it doesn't.
         */
        fun connect(roomId: String): RoomStream {
            val session = ByteArray(SESSION_BYTES).also(SecureRandom()::nextBytes)
            lateinit var stream: PacketStream
            val meetingPoint = MeetingPoint(secret(roomId), session.toHexString(), { stream.receive(it) })
            stream = PacketStream(
                send = { packet, isRepeated -> meetingPoint.pass(HOST_INBOX, session + packet, isRepeated) },
                onClosed = meetingPoint::close,
            )
            meetingPoint.open()
            try {
                meetingPoint.awaitReachable()
                stream.awaitAnswer()
            } catch (e: IOException) {
                stream.close()
                throw e
            }
            return stream.toRoomStream()
        }
    }
}
