package eu.kanade.tachiyomi.data.watchparty.connection.direct

import eu.kanade.tachiyomi.data.watchparty.connection.ReceivedBytes
import eu.kanade.tachiyomi.data.watchparty.connection.RoomStream
import org.webrtc.DataChannel
import java.io.BufferedOutputStream
import java.io.Closeable
import java.io.IOException
import java.io.OutputStream
import java.nio.ByteBuffer
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * One of the streams of a [DirectPeer].
 *
 * The channels under it take everything that is sent, without caring whether the other end reads it. A paused video
 * would fill the memory of its device, so each end tells how much it read and the other one waits.
 */
internal class DirectStream(
    private val channel: DataChannel,
    private val onClosed: (DirectStream) -> Unit,
) : DataChannel.Observer, Closeable {
    private val opened = CompletableFuture<Unit>()

    /**
     * Keeps the channel from being freed while in use.
     * Its callbacks can't take it, as calling the channel waits for them.
     */
    private val channelLock = Any()
    private val lock = ReentrantLock()
    private val canSend = lock.newCondition()
    private var unread = 0L
    private var hasEnded = false
    private var isFreed = false
    private var readSinceTold = 0
    private val isClosing = AtomicBoolean()
    private val input = ReceivedBytes(onRead = ::onRead)

    init {
        channel.registerObserver(this)
        if (channel.state() == DataChannel.State.OPEN) opened.complete(Unit)
    }

    /** @throws NoDirectConnectionException when the devices can't reach each other. */
    fun awaitOpen() {
        try {
            opened.get(OPENING_SECONDS, TimeUnit.SECONDS)
        } catch (_: ExecutionException) {
            throw NoDirectConnectionException()
        } catch (_: TimeoutException) {
            throw NoDirectConnectionException()
        }
    }

    fun toRoomStream() = RoomStream(input, BufferedOutputStream(Output(), PIECE_BYTES), isDirect = true, this) {
        input.isQuietAllowed = true
    }

    override fun onStateChange() {
        when (channel.state()) {
            DataChannel.State.OPEN -> opened.complete(Unit)
            DataChannel.State.CLOSING, DataChannel.State.CLOSED -> onEnded()
            else -> Unit
        }
    }

    override fun onMessage(buffer: DataChannel.Buffer) {
        val bytes = ByteArray(buffer.data.remaining()).also(buffer.data::get)
        if (buffer.binary) {
            // Only a device that doesn't follow the rules sends this much.
            if (input.add(bytes) > 2 * WINDOW_BYTES) onEnded()
        } else {
            val read = bytes.decodeToString().toLongOrNull()?.coerceAtLeast(0) ?: return
            lock.withLock {
                unread = (unread - read).coerceAtLeast(0)
                canSend.signalAll()
            }
        }
    }

    override fun onBufferedAmountChange(previousAmount: Long) = Unit

    private fun onRead(count: Int) {
        readSinceTold += count
        if (readSinceTold < TELL_EVERY_BYTES) return
        val told = readSinceTold
        readSinceTold = 0
        send(ByteBuffer.wrap("$told".toByteArray()), isBinary = false)
    }

    /** The channel can't be freed from its own callbacks, so that is left to whoever is using the stream. */
    private fun onEnded() {
        opened.completeExceptionally(IOException("The stream is closed"))
        input.end()
        lock.withLock {
            hasEnded = true
            canSend.signalAll()
        }
    }

    private fun send(bytes: ByteBuffer, isBinary: Boolean): Boolean = synchronized(channelLock) {
        !isFreed && channel.send(DataChannel.Buffer(bytes, isBinary))
    }

    private inner class Output : OutputStream() {
        override fun write(byte: Int) = write(byteArrayOf(byte.toByte()), 0, 1)

        override fun write(bytes: ByteArray, offset: Int, length: Int) {
            for (start in offset until offset + length step PIECE_BYTES) {
                send(bytes, start, minOf(PIECE_BYTES, offset + length - start))
            }
        }

        private fun send(bytes: ByteArray, start: Int, count: Int) {
            lock.withLock {
                while (unread + count > WINDOW_BYTES && !hasEnded) canSend.await()
                if (hasEnded) throw IOException("The stream is closed")
                unread += count
            }
            if (!send(ByteBuffer.wrap(bytes, start, count).slice(), isBinary = true)) {
                throw IOException("The stream is closed")
            }
        }
    }

    override fun close() {
        if (!isClosing.compareAndSet(false, true)) return
        onEnded()
        // What was just sent, like a goodbye, still has to leave.
        val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(FLUSH_MILLIS)
        while (channel.state() == DataChannel.State.OPEN && channel.bufferedAmount() > 0 &&
            System.nanoTime() < deadline
        ) {
            Thread.sleep(20)
        }
        synchronized(channelLock) {
            isFreed = true
            channel.unregisterObserver()
            channel.close()
            channel.dispose()
        }
        onClosed(this)
    }

    private companion object {
        const val OPENING_SECONDS = 20L
        const val PIECE_BYTES = 16 * 1024
        const val WINDOW_BYTES = 2L * 1024 * 1024
        const val TELL_EVERY_BYTES = 256 * 1024
        const val FLUSH_MILLIS = 1_000L
    }
}
