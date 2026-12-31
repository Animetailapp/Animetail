package eu.kanade.tachiyomi.data.watchparty.connection

import eu.kanade.tachiyomi.data.watchparty.room.HostMessage
import eu.kanade.tachiyomi.data.watchparty.room.ParticipantMessage
import eu.kanade.tachiyomi.data.watchparty.room.RemovalReason
import eu.kanade.tachiyomi.data.watchparty.room.WatchPartyCodec
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.Closeable
import java.io.EOFException
import java.io.IOException
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.Semaphore
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * The host's end of a room: accepts the devices of the same network, whether it's a Wi-Fi network or a Wi-Fi Direct
 * group.
 *
 * @param onMessage receives what each participant sends, from the thread of its connection.
 * @param onArrived is told how each participant came, before its first message.
 * @param onLook what to tell to a device of the same network before it enters, null to not tell anything.
 * @param onDisconnected is only called for those who sent at least the message to join.
 * @param isTaken whether it uses the id of somebody else, who may not be connected. Called from the same thread.
 * @param mayRejoin whether it's someone of the room coming back, as only they know. Called from the same thread.
 * @param mayWatch decides who gets what the servers at [videoAddress] send. Called from the thread of the connection.
 */
class RoomServer(
    private val keys: RoomKeys,
    private val accessKey: ByteArray,
    private val onMessage: (participantId: String, message: ParticipantMessage) -> Unit,
    private val onDisconnected: (participantId: String) -> Unit,
    private val onArrived: (participantId: String, way: WayIn) -> Unit = { _, _ -> },
    private val onLook: () -> HostMessage.Glimpse? = { null },
    private val isTaken: (ParticipantMessage.Join) -> Boolean = { false },
    private val mayRejoin: (ParticipantMessage.Join) -> Boolean = { false },
    private val mayWatch: (ParticipantMessage.OpenVideo) -> Boolean = { false },
    private val videoAddress: String = VideoTunnel.VIDEO_ADDRESS,
) : Closeable {
    private val server = ServerSocket()
    private val connections = ConcurrentHashMap<String, Connection>()
    private val videos = ConcurrentHashMap<String, MutableSet<Closeable>>()

    /** Those who haven't said what they want yet. */
    private val arriving = ConcurrentHashMap.newKeySet<RoomStream>()
    private val places = Semaphore(MAX_CONNECTIONS)
    private val greetings = Semaphore(MAX_GREETINGS)
    private val passwordTries = PasswordTries { TimeUnit.NANOSECONDS.toMillis(System.nanoTime()) }
    private val deadlines = ScheduledThreadPoolExecutor(
        1,
        { Thread(it, "watch-party-deadlines").apply { isDaemon = true } },
        ThreadPoolExecutor.DiscardPolicy(),
    ).apply { removeOnCancelPolicy = true }

    val port: Int get() = server.localPort

    fun start() {
        server.bind(InetSocketAddress(0))
        deadlines.scheduleWithFixedDelay(::nudgeSilent, NUDGE_CHECK_SECONDS, NUDGE_CHECK_SECONDS, TimeUnit.SECONDS)
        thread(name = "watch-party-server", isDaemon = true) {
            while (!server.isClosed) {
                val socket = try {
                    server.accept()
                } catch (_: IOException) {
                    break
                }
                try {
                    serve(RoomStream.of(socket), WayIn.SameNetwork)
                } catch (e: IOException) {
                    logcat(LogPriority.DEBUG, e) { "A device left before being attended" }
                    socket.close()
                }
            }
        }
    }

    /** Attends whoever is at the other end of [stream], from a thread of its own. */
    internal fun serve(stream: RoomStream, way: WayIn) {
        if (server.isClosed || !places.tryAcquire()) {
            stream.close()
            return
        }
        thread(name = "watch-party-participant", isDaemon = true) {
            try {
                stream.use { attend(it, way) }
            } catch (e: IOException) {
                logcat(LogPriority.DEBUG, e) { "A watch party connection ended" }
            } finally {
                places.release()
            }
        }
    }

    private fun attend(stream: RoomStream, way: WayIn) {
        val (channel, first) = greet(stream, way)
        when (first) {
            is ParticipantMessage.Join -> attendParticipant(first, channel, way, stream.isDirect)

            is ParticipantMessage.Look -> if (way == WayIn.SameNetwork) {
                onLook()?.let { channel.send(WatchPartyCodec.encode(it)) }
            }

            is ParticipantMessage.OpenVideo -> bringVideo(first, stream, channel)

            else -> throw IOException("The first message has to be the one to join")
        }
    }

    /** Whoever fails has to wait, and few can try at once. */
    private fun greet(stream: RoomStream, way: WayIn): Pair<SecureChannel, ParticipantMessage> {
        val place = stream.address ?: way
        if (accessKey.isNotEmpty() && !passwordTries.take(place)) throw IOException("Too many wrong passwords")
        if (!greetings.tryAcquire(
                GREETING_SECONDS,
                TimeUnit.SECONDS,
            )
        ) {
            throw IOException("Too many are entering at once")
        }
        // Silent connections would leave no place for the others.
        val deadline = deadlines.schedule(stream::close, GREETING_SECONDS, TimeUnit.SECONDS)
        arriving += stream
        try {
            if (server.isClosed) throw IOException("The room is closed")
            val channel = SecureChannel.accept(stream.input, stream.output, keys, accessKey, stream)
            val first = channel.receive()
            passwordTries.giveBack(place)
            return channel to WatchPartyCodec.decodeParticipantMessage(first)
        } catch (e: EOFException) {
            // They found another way in and tried no password.
            passwordTries.giveBack(place)
            throw e
        } catch (e: IOException) {
            turnAway(stream)
            throw e
        } finally {
            deadline.cancel(false)
            arriving -= stream
            greetings.release()
        }
    }

    /**
     * Closing a connection with something unread discards what was sent through it, and whoever used another password
     * wouldn't find out. So it's left to them to close it, for as long as they have to wait anyway.
     */
    private fun turnAway(stream: RoomStream) {
        val since = System.nanoTime()
        val closing = deadlines.schedule(stream::close, FAILED_GREETING_MILLIS, TimeUnit.MILLISECONDS)
        try {
            val discarded = ByteArray(DISCARDED_BYTES)
            do {
                val count = stream.input.read(discarded)
            } while (count >= 0)
        } catch (_: IOException) {
            // They left, or their time is over.
        }
        closing.cancel(false)
        stream.close()
        val waited = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - since)
        Thread.sleep((FAILED_GREETING_MILLIS - waited).coerceAtLeast(0))
    }

    /** Before their silence is taken for a lost connection. */
    private fun nudgeSilent() {
        val nudge = WatchPartyCodec.encode(HostMessage.StillThere)
        connections.values.filter(Connection::isToNudge).forEach { it.send(nudge) }
    }

    private fun attendParticipant(
        join: ParticipantMessage.Join,
        channel: SecureChannel,
        way: WayIn,
        isDirect: Boolean,
    ) {
        val id = join.participantId
        if (isTaken(join)) {
            // What it sends next would be taken as said by the other one.
            channel.send(WatchPartyCodec.encode(HostMessage.Removed(RemovalReason.Refused)))
            throw IOException("The id is the one of another participant")
        }
        val connection = Connection(id, channel, if (isDirect) SILENT_SECONDS else RELAYED_SILENT_SECONDS)
        val previous = connections.putIfAbsent(id, connection)
        if (previous != null) {
            // Whoever is connected keeps its place even if someone else uses its id, but a device that changes networks
            // comes back before its old connection looks lost.
            if (!mayRejoin(join) || !connections.replace(id, previous, connection)) {
                connection.close()
                throw IOException("The participant is already connected")
            }
            previous.close()
        }
        try {
            if (server.isClosed) throw IOException("The room is closed")
            onArrived(id, way)
            onMessage(join.participantId, join)
            val budget = MessageBudget()
            while (true) {
                val message = WatchPartyCodec.decodeParticipantMessage(channel.receive())
                if (!budget.take()) throw IOException("The participant sends too much")
                connection.onHeard()
                if (message !is ParticipantMessage.Join) onMessage(id, message)
            }
        } finally {
            connection.close()
            // At once, or whoever comes back meanwhile would be told as gone.
            connections.computeIfPresent(id) { _, current ->
                if (current === connection) null.also { onDisconnected(id) } else current
            }
        }
    }

    // Never through the relay, which is only meant for messages.
    private fun bringVideo(request: ParticipantMessage.OpenVideo, stream: RoomStream, channel: SecureChannel) {
        if (!stream.isDirect || !mayWatch(request)) throw IOException("The video isn't shared with this participant")
        val opened = videos.getOrPut(request.participantId) { ConcurrentHashMap.newKeySet() }
        opened += stream
        try {
            Socket(videoAddress, request.port).use {
                stream.allowQuiet()
                channel.pipe(it)
            }
        } finally {
            opened -= stream
        }
    }

    /** Sends [message] without waiting, to everyone when [participantId] is null. */
    fun send(participantId: String?, message: HostMessage) {
        val bytes = WatchPartyCodec.encode(message)
        if (participantId == null) {
            // Those still waiting have to know that the room is over.
            val isForAll = message is HostMessage.Removed
            connections.values.filter { isForAll || it.isAdmitted }.forEach { it.send(bytes) }
        } else {
            val connection = connections[participantId] ?: return
            if (message is HostMessage.Welcome) connection.isAdmitted = true
            connection.send(bytes)
            if (message is HostMessage.Removed) {
                connection.closeAfterSending()
                closeInBackground(videos.remove(participantId).orEmpty())
            }
        }
    }

    override fun close() {
        server.close()
        deadlines.shutdownNow()
        connections.values.forEach(Connection::closeAfterSending)
        closeInBackground(videos.values.flatten() + arriving)
    }

    /** Each one may wait for what it was sending, and this is called from the main thread. */
    private fun closeInBackground(streams: Collection<Closeable>) {
        if (streams.isEmpty()) return
        thread(name = "watch-party-close", isDaemon = true) { streams.forEach(Closeable::close) }
    }

    /** Has its own thread to send, so a slow device doesn't hold back the others. */
    private class Connection(
        val participantId: String,
        private val channel: SecureChannel,
        private val silentSeconds: Long,
    ) : Closeable {
        /** Those waiting for the host's approval don't see what happens in the room. */
        @Volatile
        var isAdmitted = false

        /** When it was last heard, or nudged for being silent. */
        @Volatile
        private var heardAtNanos = System.nanoTime()

        private val pending = LinkedBlockingQueue<ByteArray>(MAX_PENDING_MESSAGES)

        init {
            thread(name = "watch-party-sender", isDaemon = true) {
                try {
                    while (true) channel.send(pending.take().takeIf { it.isNotEmpty() } ?: break)
                } catch (e: IOException) {
                    logcat(LogPriority.DEBUG, e) { "A watch party message couldn't be sent" }
                } finally {
                    channel.close()
                }
            }
        }

        fun onHeard() {
            heardAtNanos = System.nanoTime()
        }

        /** Each time it's true counts as a nudge. */
        fun isToNudge(): Boolean {
            val isSilent = System.nanoTime() - heardAtNanos > TimeUnit.SECONDS.toNanos(silentSeconds)
            if (isSilent) onHeard()
            return isSilent
        }

        fun send(bytes: ByteArray) {
            if (pending.offer(bytes)) return
            // This is called from the main thread, and closing may still have to write.
            thread(name = "watch-party-close", isDaemon = true, block = ::close)
        }

        fun closeAfterSending() = send(END)

        override fun close() {
            channel.close()
            pending.clear()
            pending.offer(END)
        }
    }

    private companion object {
        const val MAX_CONNECTIONS = 120
        const val GREETING_SECONDS = 15L
        const val MAX_GREETINGS = 16
        const val FAILED_GREETING_MILLIS = 2_000L
        const val DISCARDED_BYTES = 1_024
        const val MAX_PENDING_MESSAGES = 200

        // Participants ping every 3 seconds, or every minute through a relay.
        const val SILENT_SECONDS = 4L
        const val RELAYED_SILENT_SECONDS = 75L
        const val NUDGE_CHECK_SECONDS = 1L
        val END = ByteArray(0)
    }
}

/** A participant connected to the device of the host, directly or through a server that only passes on what they send. */
class RoomClient private constructor(
    private val channel: SecureChannel,
    override val openStream: (() -> RoomStream)?,
) : RoomLink, Closeable by channel {
    override fun send(message: ParticipantMessage) = channel.send(WatchPartyCodec.encode(message))

    override fun receive(): HostMessage = WatchPartyCodec.decodeHostMessage(channel.receive())

    companion object {
        /** Connects to a device of this network. */
        internal fun connect(
            address: LanAddress,
            roomId: String,
            accessKey: ByteArray,
            timeoutMillis: Int = CONNECT_TIMEOUT_MILLIS,
        ): RoomClient = join(RoomStream.connect(address, timeoutMillis), roomId, accessKey) {
            RoomStream.connect(address, CONNECT_TIMEOUT_MILLIS)
        }

        /** Enters through [stream], which is closed if it can't. */
        internal fun join(
            stream: RoomStream,
            roomId: String,
            accessKey: ByteArray,
            openStream: (() -> RoomStream)?,
        ): RoomClient = try {
            RoomClient(SecureChannel.join(stream.input, stream.output, roomId, accessKey, stream), openStream)
        } catch (e: IOException) {
            stream.close()
            throw e
        }

        private const val CONNECT_TIMEOUT_MILLIS = 6_000
    }
}
