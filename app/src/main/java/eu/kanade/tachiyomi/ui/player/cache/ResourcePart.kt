package eu.kanade.tachiyomi.ui.player.cache

import java.io.IOException
import java.io.InputStream
import java.io.InterruptedIOException
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/** A request for part of a resource that can be cancelled while it's being read. */
interface PartRequest {
    /** @throws IOException when the host doesn't answer with exactly that part. */
    fun open(): InputStream

    fun cancel()
}

/**
 * Downloads [size] bytes of a resource from [start] in the background, while another thread reads what has arrived.
 *
 * Several connections can download the same part: hosts that limit each connection answer some of them in a second and
 * others in half a minute, so a second one often overtakes the first.
 *
 * @param request asks for the bytes `[start, endInclusive]`.
 */
internal class ResourcePart(
    val start: Long,
    val size: Int,
    private val request: (start: Long, endInclusive: Long) -> PartRequest,
) {
    val end: Long get() = start + size

    private val lock = ReentrantLock()
    private val changed = lock.newCondition()
    private val requests = ConcurrentLinkedQueue<PartRequest>()

    // All of these are guarded by the lock. The connections write the same bytes, so they can share the array.
    private var bytes: ByteArray? = null
    private var filled = 0
    private var connections = 0
    private var lastStartedAt: Long? = null
    private var failure: IOException? = null

    @Volatile
    private var isCancelled = false

    val isComplete: Boolean get() = lock.withLock { filled == size }

    val hasFailed: Boolean get() = lock.withLock { failure != null }

    /** Adds a connection that downloads what is missing. */
    fun downloadOn(executor: Executor) {
        lock.withLock { connections++ }
        executor.execute(::download)
    }

    /** Adds a connection if the part isn't complete [patienceMillis] after the last one started. */
    fun helpIfLate(executor: Executor, patienceMillis: Long) {
        val isLate = lock.withLock {
            val startedAt = lastStartedAt
            startedAt != null && filled < size && failure == null && connections in 1 until MAX_CONNECTIONS &&
                System.nanoTime() - startedAt > TimeUnit.MILLISECONDS.toNanos(patienceMillis)
        }
        if (isLate) downloadOn(executor)
    }

    private fun download() {
        lock.withLock { lastStartedAt = System.nanoTime() }
        var failures = 0
        var timeouts = 0
        var cause: IOException? = null
        while (cause == null && !isCancelled && !isComplete) {
            try {
                downloadRest()
            } catch (e: Exception) {
                val gaveUp = if (e is InterruptedIOException) ++timeouts == MAX_TIMEOUTS else ++failures == MAX_FAILURES
                if (gaveUp) cause = e as? IOException ?: IOException(e)
            }
        }
        lock.withLock {
            connections--
            // Another connection may still bring it
            if (cause != null && connections == 0 && filled < size) fail(cause)
        }
        if (isComplete) requests.forEach(PartRequest::cancel)
    }

    /** Goes on after what any connection already downloaded. */
    private fun downloadRest() {
        val target: ByteArray
        var position: Int
        lock.withLock {
            target = bytes ?: ByteArray(size).also { bytes = it }
            position = filled
        }
        val partRequest = request(start + position, end - 1)
        requests += partRequest
        // Cancelled before there was a request to cancel
        if (isCancelled) return partRequest.cancel()
        partRequest.open().use { stream ->
            while (position < size) {
                val read = stream.read(target, position, size - position)
                if (read == -1) throw IOException("The part at $start ended after $position bytes")
                position += read
                lock.withLock {
                    if (position > filled) {
                        filled = position
                        changed.signalAll()
                    }
                }
            }
        }
    }

    private fun fail(cause: IOException) = lock.withLock {
        failure = cause
        changed.signalAll()
    }

    /**
     * Waits until there are bytes after the first [from] ones, for up to [timeoutMillis].
     *
     * @return how many there are, 0 if none arrived in time.
     * @throws IOException when they can't be downloaded.
     */
    fun awaitBytes(from: Int = 0, timeoutMillis: Long = Long.MAX_VALUE): Int = lock.withLock {
        var nanosLeft = TimeUnit.MILLISECONDS.toNanos(timeoutMillis)
        while (filled <= from) {
            failure?.let { throw IOException("Couldn't download the part at $start", it) }
            if (nanosLeft <= 0) return 0
            nanosLeft = changed.awaitNanos(nanosLeft)
        }
        filled - from
    }

    /** Copies up to [count] bytes after the first [from] ones, waiting for them if needed. */
    fun read(from: Int, buffer: ByteArray, offset: Int, count: Int): Int {
        val copied = minOf(count, awaitBytes(from))
        System.arraycopy(bytes!!, from, buffer, offset, copied)
        return copied
    }

    fun cancel() {
        isCancelled = true
        requests.forEach(PartRequest::cancel)
        // It may still be waiting for a thread, and then nothing else would tell its reader.
        if (!isComplete) fail(IOException("The part at $start was cancelled"))
    }

    private companion object {
        const val MAX_CONNECTIONS = 4
        const val MAX_FAILURES = 2
        const val MAX_TIMEOUTS = 4
    }
}
