package eu.kanade.tachiyomi.data.watchparty.connection

import java.io.IOException
import java.io.InputStream
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * Reads as a stream what arrives in pieces from another thread.
 *
 * @param onRead receives how many bytes were taken, for whoever sends to know it can go on.
 */
internal class ReceivedBytes(
    private val silenceTimeoutMillis: Int = RoomStream.SILENCE_TIMEOUT_MILLIS,
    private val onRead: (Int) -> Unit = {},
) : InputStream() {
    private val pieces = LinkedBlockingQueue<ByteArray>()
    private val waiting = AtomicLong()
    private var current = END
    private var position = 0

    @Volatile
    var isQuietAllowed = false

    /** @return how many bytes are waiting to be read. */
    fun add(piece: ByteArray): Long {
        if (piece.isNotEmpty()) pieces.add(piece)
        return waiting.addAndGet(piece.size.toLong())
    }

    fun end() {
        pieces.add(END)
    }

    override fun read(): Int {
        val single = ByteArray(1)
        return if (read(single, 0, 1) == -1) -1 else single[0].toInt() and 0xFF
    }

    override fun read(target: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (position == current.size) {
            val next = next()
            if (next.isEmpty()) {
                end()
                return -1
            }
            current = next
            position = 0
        }
        val count = minOf(length, current.size - position)
        current.copyInto(target, offset, position, position + count)
        position += count
        waiting.addAndGet(-count.toLong())
        onRead(count)
        return count
    }

    private fun next(): ByteArray {
        while (true) {
            pieces.poll(silenceTimeoutMillis.toLong(), TimeUnit.MILLISECONDS)?.let { return it }
            if (!isQuietAllowed) throw IOException("The other device is silent")
        }
    }

    private companion object {
        val END = ByteArray(0)
    }
}
