package eu.kanade.tachiyomi.ui.player.cache

import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.ConcurrentLinkedDeque
import java.util.concurrent.Executor

/**
 * Body of a resource from [offset] on that is downloaded over several connections while its host is slow. Some hosts
 * limit each connection to about the video's bitrate or less, often only after a fast start, so the speed is
 * measured all along.
 *
 * Parts that can't be downloaded halve the number of connections, down to a single one.
 *
 * @param source the resource opened at [offset]. Null when the host is known to be slow, to start with the parts.
 * @param length size of the whole resource.
 * @param requestPart asks for the bytes `[start, endInclusive]`.
 * @param reopen opens the resource at the given position.
 * @param isKnownSlow skips measuring the host.
 * @param onSlowHost called when the host was measured and is slow.
 */
class ParallelPartStream(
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

    private var position = offset

    private var measuredBytes = 0L
    private var measuredNanos = 0L
    private var hasReadSource = false
    private var windowBytes = FIRST_WINDOW_BYTES

    private val parts = ConcurrentLinkedDeque<ResourcePart>()
    private var connections = CONNECTIONS
    private var requestedParts = 0
    private var nextPartStart = 0L

    @Volatile
    private var hasYielded = false

    // The first connection goes on up to here, so nothing waits for the others to be opened.
    private var sourceEnd = Long.MAX_VALUE

    init {
        if (isKnownSlow) switchToParts()
    }

    /**
     * Waits for the first bytes, to find out whether the host still serves the resource.
     *
     * @throws IOException when they can't be downloaded.
     */
    fun awaitFirstPart() {
        parts.peekFirst()?.awaitBytes()
    }

    /**
     * Gives its connections up to a newer request for the same video; if this one is still read, it goes on with a
     * single connection. The player only closes the old request once the new one answers, which would otherwise wait
     * for all the parts of the old one. Can be called from any thread.
     */
    fun yieldConnections() {
        hasYielded = true
        parts.forEach(ResourcePart::cancel)
    }

    override fun read(): Int {
        val single = ByteArray(1)
        return if (read(single, 0, 1) == -1) -1 else single[0].toInt() and 0xFF
    }

    override fun read(buffer: ByteArray, offset: Int, count: Int): Int {
        if (count == 0) return 0
        while (position < length) {
            if (position < sourceEnd) return readSource(buffer, offset, count)
            closeSource()
            try {
                return readPart(buffer, offset, count)
            } catch (e: IOException) {
                logcat(LogPriority.DEBUG, e) { "Going on with fewer connections" }
                useFewerConnections()
            }
        }
        return -1
    }

    override fun close() {
        cancelParts()
        closeSource()
    }

    private fun readSource(buffer: ByteArray, offset: Int, count: Int): Int {
        val connection = source ?: return -1
        val startedAt = nanoTime()
        val read = connection.read(buffer, offset, minOf(count.toLong(), sourceEnd - position).toInt())
        if (read <= 0) return read
        position += read
        // The wait for the first bytes tells how far the host is, not how fast.
        if (hasReadSource) measuredNanos += nanoTime() - startedAt
        hasReadSource = true
        measuredBytes += read
        if (measuredBytes >= windowBytes) checkSpeed()
        return read
    }

    // Only counts the time spent waiting for the host: a player with a full buffer reads slowly from any host.
    private fun checkSpeed() {
        val isSlow = measuredNanos > measuredBytes * SLOW_NANOS_PER_BYTE
        measuredBytes = 0
        measuredNanos = 0
        windowBytes = WINDOW_BYTES
        if (isSlow && sourceEnd == Long.MAX_VALUE && !hasYielded && connections >= MIN_CONNECTIONS) {
            onSlowHost()
            switchToParts()
        }
    }

    private fun switchToParts() {
        nextPartStart = if (source == null) position else position + FIRST_PART_BYTES
        if (nextPartStart >= length) return
        sourceEnd = nextPartStart
        requestParts()
    }

    private fun readPart(buffer: ByteArray, offset: Int, count: Int): Int {
        requestParts()
        val part = parts.peekFirst() ?: throw IOException("The connections were given up")
        val read = part.read((position - part.start).toInt(), buffer, offset, count)
        position += read
        if (position == part.start + part.size) parts.removeFirst()
        return read
    }

    // More parts than connections, so none is idle while the first part, the one being played, isn't complete.
    private fun requestParts() {
        while (!hasYielded && parts.size < connections * 3 / 2 && nextPartStart < length) {
            // Small parts at first: together they bring the start of the video sooner.
            val partBytes = if (requestedParts++ < FIRST_PARTS) FIRST_PART_BYTES else PART_BYTES
            val part = ResourcePart(nextPartStart, minOf(partBytes, length - nextPartStart).toInt(), requestPart)
            nextPartStart += part.size
            parts += part
            executor.execute(part)
        }
        // A newer request may have arrived meanwhile, and only cancelled the parts there were by then
        if (hasYielded) parts.forEach(ResourcePart::cancel)
    }

    private fun useFewerConnections() {
        cancelParts()
        connections /= 2
        if (hasYielded || connections < MIN_CONNECTIONS) {
            sourceEnd = Long.MAX_VALUE
            source = reopen(position)
        } else {
            nextPartStart = position
        }
    }

    private fun cancelParts() {
        parts.forEach(ResourcePart::cancel)
        parts.clear()
    }

    private fun closeSource() {
        source?.close()
        source = null
    }

    companion object {
        /** Connections that download parts at the same time. */
        const val CONNECTIONS = 16
        private const val MIN_CONNECTIONS = 4

        private const val FIRST_PARTS = 32
        private const val FIRST_PART_BYTES = 128 * 1024L

        // Large enough to make up for hosts that take several seconds to answer each request
        private const val PART_BYTES = 1024 * 1024L

        private const val FIRST_WINDOW_BYTES = 64 * 1024L
        private const val WINDOW_BYTES = 512 * 1024L

        // Under some 500 KB/s. Mp4Upload gives between 220 and 490 KB/s at the start of each connection
        private const val SLOW_NANOS_PER_BYTE = 1900L
    }
}
