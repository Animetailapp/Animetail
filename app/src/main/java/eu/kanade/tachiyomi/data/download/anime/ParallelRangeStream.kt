package eu.kanade.tachiyomi.data.download.anime

import java.io.IOException
import java.io.InputStream
import java.util.ArrayDeque
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Future

/**
 * Reads the bytes [start] until [end] (exclusive) of a resource in order, while fetching the next
 * [parallelism] chunks of [chunkSize] bytes at the same time. Hosts such as MP4Upload limit the speed
 * of each connection, so a single sequential read downloads barely faster than real time.
 *
 * Chunks start at multiples of [chunkSize], so that reading the file again asks for the same ones.
 *
 * At most [parallelism] chunks are held in memory. Closing the stream cancels the chunks still in
 * flight, e.g. when FFmpeg seeks elsewhere in the file.
 *
 * @param fetchChunk fetches the bytes from its first argument to its second (inclusive).
 */
internal class ParallelRangeStream(
    start: Long,
    private val end: Long,
    private val chunkSize: Long,
    private val parallelism: () -> Int,
    private val executor: ExecutorService,
    private val fetchChunk: (Long, Long) -> ByteArray,
) : InputStream() {

    private val pending = ArrayDeque<Future<ByteArray>>()
    private var nextChunkStart = start
    private var chunk = ByteArray(0)
    private var chunkPosition = 0

    @Volatile
    private var closed = false

    init {
        fillQueue()
    }

    override fun read(): Int {
        val buffer = ByteArray(1)
        return if (read(buffer, 0, 1) == -1) -1 else buffer[0].toInt() and 0xff
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        if (len == 0) return 0
        if (chunkPosition == chunk.size && !nextChunk()) return -1
        val n = minOf(len, chunk.size - chunkPosition)
        System.arraycopy(chunk, chunkPosition, b, off, n)
        chunkPosition += n
        return n
    }

    private fun nextChunk(): Boolean {
        if (closed) throw IOException("Stream closed")
        val future = pending.pollFirst() ?: return false
        chunk = try {
            future.get()
        } catch (e: ExecutionException) {
            throw e.cause as? IOException ?: IOException(e.cause)
        }
        chunkPosition = 0
        fillQueue()
        return true
    }

    private fun fillQueue() {
        while (pending.size < parallelism() && nextChunkStart < end) {
            val from = nextChunkStart
            val to = minOf((from / chunkSize + 1) * chunkSize, end) - 1
            pending.addLast(executor.submit<ByteArray> { fetchChunk(from, to) })
            nextChunkStart = to + 1
        }
    }

    override fun close() {
        closed = true
        pending.forEach { it.cancel(true) }
        pending.clear()
    }
}
