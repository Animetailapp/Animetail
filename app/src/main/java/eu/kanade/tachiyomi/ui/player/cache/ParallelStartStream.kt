package eu.kanade.tachiyomi.ui.player.cache

import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.CancellationException
import java.util.concurrent.ConcurrentLinkedDeque
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executor
import java.util.concurrent.FutureTask

/** A request for part of a resource that can be cancelled while it's being read. */
interface PartRequest {
    /** @throws IOException when the host doesn't answer with exactly that part. */
    fun readBytes(): ByteArray

    fun cancel()
}

/**
 * Body of a resource from [offset] on whose first megabytes are downloaded over several connections when its host is
 * slow. Some hosts limit each connection to about the video's bitrate, and an MP4 only starts once its
 * index, often a couple of megabytes, is complete.
 *
 * What follows the parts, or the first one that can't be downloaded, comes from a single connection again.
 *
 * @param source the resource opened at [offset]. Null when the host is known to be slow, to start with the parts.
 * @param length size of the whole resource.
 * @param requestPart asks for the bytes `[start, endInclusive]`.
 * @param reopen opens the resource at the given position.
 * @param isKnownSlow skips measuring the host.
 * @param onSlowHost called when the host was measured and is slow.
 */
class ParallelStartStream(
    private var source: InputStream?,
    offset: Long,
    private val length: Long,
    private val executor: Executor,
    private val requestPart: (start: Long, endInclusive: Long) -> PartRequest,
    private val reopen: (position: Long) -> InputStream,
    isKnownSlow: Boolean = source == null,
    private val onSlowHost: () -> Unit = {},
    private val nanoTime: () -> Long = System::nanoTime,
) : InputStream() {

    private class Part(val start: Long, val request: PartRequest) {
        val download = FutureTask { request.readBytes() }

        fun readBytes(): ByteArray = try {
            download.get()
        } catch (e: ExecutionException) {
            throw IOException("Couldn't download the part at $start", e)
        } catch (e: CancellationException) {
            throw IOException("The part at $start was cancelled", e)
        }

        fun cancel() {
            download.cancel(false)
            request.cancel()
        }
    }

    private val measureStart = offset
    private var position = offset
    private var readingNanos = 0L
    private var isMeasured = isKnownSlow
    private val parts = ConcurrentLinkedDeque<Part>()

    @Volatile
    private var hasYielded = false

    // The first connection goes on up to here, so nothing waits for the others to be opened.
    private var sourceEnd = Long.MAX_VALUE

    init {
        if (isKnownSlow) requestParts()
    }

    /**
     * Waits for the first part, to find out whether the host still serves the resource.
     *
     * @throws IOException when it can't be downloaded.
     */
    fun awaitFirstPart() {
        parts.peekFirst()?.readBytes()
    }

    /**
     * Gives its connections up to a newer request for the same video; if this one is still read, it goes on with a
     * single connection. The player only closes the old request once the new one answers, which would otherwise wait
     * for all the parts of the old one. Can be called from any thread.
     */
    fun yieldConnections() {
        hasYielded = true
        parts.forEach(Part::cancel)
    }

    override fun read(): Int {
        val single = ByteArray(1)
        return if (read(single, 0, 1) == -1) -1 else single[0].toInt() and 0xFF
    }

    override fun read(buffer: ByteArray, offset: Int, count: Int): Int {
        if (count == 0) return 0
        if (position >= length) return -1
        if (position < sourceEnd) return readSource(buffer, offset, count)
        val part = parts.first()
        val bytes = try {
            part.readBytes()
        } catch (e: IOException) {
            logcat(LogPriority.DEBUG, e) { "Going on with a single connection" }
            continueWithSingleConnection()
            return readSource(buffer, offset, count)
        }
        val from = (position - part.start).toInt()
        val copied = minOf(count, bytes.size - from)
        System.arraycopy(bytes, from, buffer, offset, copied)
        position += copied
        if (from + copied == bytes.size) {
            parts.removeFirst()
            if (parts.isEmpty() && position < length) continueWithSingleConnection()
        }
        return copied
    }

    override fun close() {
        cancelParts()
        source?.close()
    }

    private fun readSource(buffer: ByteArray, offset: Int, count: Int): Int {
        val connection = source ?: return -1
        val startedAt = nanoTime()
        val read = connection.read(buffer, offset, minOf(count.toLong(), sourceEnd - position).toInt())
        // The wait for the first bytes tells how far the host is, not how fast.
        if (position > measureStart) readingNanos += nanoTime() - startedAt
        if (read > 0) position += read
        if (!isMeasured && position - measureStart >= MEASURED_BYTES) {
            isMeasured = true
            if (readingNanos > SLOW_NANOS) {
                onSlowHost()
                requestParts()
            }
        }
        return read
    }

    private fun requestParts() {
        if (hasYielded) return
        val firstPart = if (source == null) position else position + PART_BYTES
        val end = minOf(length, firstPart + PART_BYTES * MAX_PARTS)
        for (start in firstPart until end step PART_BYTES) {
            val part = Part(start, requestPart(start, minOf(start + PART_BYTES, end) - 1))
            parts += part
            executor.execute(part.download)
        }
        if (parts.isNotEmpty()) sourceEnd = firstPart
        // A newer request may have arrived meanwhile, and only cancelled the parts there were by then
        if (hasYielded) parts.forEach(Part::cancel)
    }

    private fun continueWithSingleConnection() {
        cancelParts()
        sourceEnd = Long.MAX_VALUE
        source?.close()
        source = reopen(position)
    }

    private fun cancelParts() {
        parts.forEach(Part::cancel)
        parts.clear()
    }

    companion object {
        /** Connections that download parts at the same time. */
        const val CONNECTIONS = 8
        private const val PART_BYTES = 128 * 1024L
        private const val MAX_PARTS = 32
        private const val MEASURED_BYTES = 64 * 1024L

        // Under some 500 KB/s. Mp4Upload gives between 220 and 490 KB/s at the start of each connection
        private const val SLOW_NANOS = 125_000_000L
    }
}
