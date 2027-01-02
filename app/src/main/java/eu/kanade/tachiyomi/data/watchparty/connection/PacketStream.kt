package eu.kanade.tachiyomi.data.watchparty.connection

import okio.Buffer
import java.io.BufferedOutputStream
import java.io.Closeable
import java.io.IOException
import java.io.OutputStream
import java.nio.BufferUnderflowException
import java.nio.ByteBuffer
import java.util.TreeMap
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * A stream over something that passes on packets but may lose, repeat or disorder them, and only lets a few through.
 *
 * What is written at almost the same time goes in one packet. Each one is sent again until the other device says that it
 * arrived, which it does along with its own packets when it has any.
 *
 * @param send passes on a packet. The repeated ones are worth sending by more ways.
 */
internal class PacketStream(
    private val send: (packet: ByteArray, isRepeated: Boolean) -> Unit,
    private val onClosed: () -> Unit = {},
) : Closeable {
    private class Sent(val data: ByteArray, val firstMillis: Long) {
        var lastMillis = firstMillis
    }

    // Everything below is only used from this thread.
    private val worker = Executors.newSingleThreadScheduledExecutor {
        Thread(it, "watch-party-packets").apply { isDaemon = true }
    }
    private val received = ReceivedBytes(SILENCE_TIMEOUT_MILLIS)
    private val answered = CompletableFuture<Unit>()
    private val pending = Buffer()
    private val unanswered = TreeMap<Int, Sent>()
    private val early = mutableMapOf<Int, ByteArray>()
    private var lastSent = 0
    private var lastReceived = 0
    private var available = PACKETS_AT_ONCE.toDouble()
    private var availableAtMillis = now()
    private var flush: ScheduledFuture<*>? = null
    private var answer: ScheduledFuture<*>? = null

    /** The last packet of the other device before it closed, which may arrive after being told so. */
    private var lastToReceive: Int? = null
    private var isEnding = false

    @Volatile
    private var isClosed = false

    init {
        worker.scheduleWithFixedDelay(::repeatLost, REPEAT_MILLIS, REPEAT_MILLIS / 3, TimeUnit.MILLISECONDS)
    }

    /** @throws IOException when the other device doesn't say anything. */
    fun awaitAnswer() {
        onWorker { sendData(ByteArray(0)) }
        try {
            answered.get(ANSWER_SECONDS, TimeUnit.SECONDS)
        } catch (e: TimeoutException) {
            throw IOException("The other device doesn't answer", e)
        } catch (e: ExecutionException) {
            throw IOException("The stream is closed", e)
        }
    }

    fun receive(packet: ByteArray) = onWorker {
        val reader = ByteBuffer.wrap(packet)
        try {
            val kind = reader.get()
            val number = reader.int
            onAnswered(reader.int)
            when (kind) {
                DATA -> onData(number, ByteArray(reader.remaining()).also(reader::get))
                END -> onEnd(number)
            }
        } catch (_: BufferUnderflowException) {
            // Not one of these packets
        }
    }

    fun toRoomStream() = RoomStream(received, BufferedOutputStream(Output(), MAX_DATA_BYTES), isDirect = false, this)

    private fun onAnswered(upTo: Int) {
        val arrived = unanswered.headMap(upTo, true)
        if (arrived.isEmpty()) return
        arrived.clear()
        answered.complete(Unit)
        if (isEnding && unanswered.isEmpty()) return end()
        if (pending.size > 0) flushSoon()
    }

    private fun onData(number: Int, data: ByteArray) {
        if (number in lastReceived + 1..lastReceived + MAX_UNANSWERED) early[number] = data
        while (true) {
            received.add(early.remove(lastReceived + 1) ?: break)
            lastReceived++
        }
        if (hasEverything()) return onEnd(lastReceived)
        if (answer == null) answer = schedule(ANSWER_DELAY_MILLIS) { transmit(ANSWER, 0) }
    }

    private fun onEnd(last: Int) {
        lastToReceive = last
        if (!hasEverything()) return
        // The other device waits for it before going away.
        transmit(ANSWER, 0)
        end()
    }

    private fun hasEverything() = lastToReceive?.let { lastReceived >= it } == true

    private fun flushSoon() {
        if (flush != null) return
        val untilAllowed = ((1 - allowance()) * MILLIS_PER_PACKET).toLong()
        flush = schedule(maxOf(BATCH_MILLIS, untilAllowed)) {
            flush = null
            if (pending.size > 0 && unanswered.size < MAX_UNANSWERED) {
                sendData(pending.readByteArray(minOf(pending.size, MAX_DATA_BYTES.toLong())))
                if (pending.size > 0) flushSoon()
            }
        }
    }

    private fun sendData(data: ByteArray) {
        lastSent++
        unanswered[lastSent] = Sent(data, now())
        transmit(DATA, lastSent, data)
    }

    private fun repeatLost() {
        val now = now()
        val oldest = unanswered.values.firstOrNull() ?: return
        if (now - oldest.firstMillis > LOST_MILLIS) return end()
        unanswered.forEach { (number, sent) ->
            if (now - sent.lastMillis < REPEAT_MILLIS) return@forEach
            sent.lastMillis = now
            transmit(DATA, number, sent.data, isRepeated = true)
            if (isEnding) transmit(END, lastSent, isRepeated = true)
        }
    }

    private fun transmit(kind: Byte, number: Int, data: ByteArray = ByteArray(0), isRepeated: Boolean = false) {
        answer?.cancel(false)
        answer = null
        // The repeated ones go anyway, and would leave the new ones waiting for long after a cut.
        available = maxOf(allowance() - 1, 0.0)
        val packet = ByteBuffer.allocate(
            HEADER_BYTES + data.size,
        ).put(kind).putInt(number).putInt(lastReceived).put(data)
        send(packet.array(), isRepeated)
    }

    /** How many packets can go now. The servers cut whoever sends too many, so after a few they are spaced out. */
    private fun allowance(): Double {
        val now = now()
        val recovered = (now - availableAtMillis).toDouble() / MILLIS_PER_PACKET
        available = minOf(PACKETS_AT_ONCE.toDouble(), available + recovered)
        availableAtMillis = now
        return available
    }

    private fun end() {
        received.end()
        answered.completeExceptionally(IOException("The stream is closed"))
        isClosed = true
        worker.shutdownNow()
        onClosed()
    }

    /** What was already written still arrives, unless the other device takes too long. */
    override fun close() = onWorker {
        if (isEnding) return@onWorker
        isEnding = true
        isClosed = true
        received.end()
        while (pending.size > 0) sendData(pending.readByteArray(minOf(pending.size, MAX_DATA_BYTES.toLong())))
        transmit(END, lastSent, isRepeated = true)
        if (unanswered.isEmpty()) end() else schedule(LINGER_MILLIS, ::end)
    }

    private fun schedule(millis: Long, action: () -> Unit) = worker.schedule(action, millis, TimeUnit.MILLISECONDS)

    private fun onWorker(action: () -> Unit) {
        try {
            worker.execute(action)
        } catch (_: RejectedExecutionException) {
            // Closed
        }
    }

    private fun now() = TimeUnit.NANOSECONDS.toMillis(System.nanoTime())

    private inner class Output : OutputStream() {
        override fun write(byte: Int) = write(byteArrayOf(byte.toByte()), 0, 1)

        override fun write(bytes: ByteArray, offset: Int, length: Int) {
            if (isClosed) throw IOException("The stream is closed")
            val written = bytes.copyOfRange(offset, offset + length)
            onWorker {
                pending.write(written)
                if (pending.size > MAX_PENDING_BYTES) end() else flushSoon()
            }
        }
    }

    private companion object {
        const val DATA: Byte = 0
        const val ANSWER: Byte = 1
        const val END: Byte = 2
        const val HEADER_BYTES = 9
        const val MAX_DATA_BYTES = 16 * 1024
        const val MAX_PENDING_BYTES = 512L * 1024
        const val MAX_UNANSWERED = 16
        const val BATCH_MILLIS = 80L
        const val ANSWER_DELAY_MILLIS = 1_000L
        const val REPEAT_MILLIS = 3_000L
        const val LINGER_MILLIS = 5_000L
        const val LOST_MILLIS = 45_000L
        const val ANSWER_SECONDS = 12L
        const val PACKETS_AT_ONCE = 20
        const val MILLIS_PER_PACKET = 1_500L

        /** Participants ping less through a server, see [RoomClient.isDirect]. */
        const val SILENCE_TIMEOUT_MILLIS = 150_000
    }
}
