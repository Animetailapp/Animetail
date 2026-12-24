package eu.kanade.tachiyomi.ui.player.cache

import java.io.IOException
import java.io.InputStream
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/** A request for part of a resource that can be cancelled while it's being read. */
interface PartRequest {
    /** @throws IOException when the host doesn't answer with exactly that part. */
    fun open(): InputStream

    fun cancel()
}

/**
 * Downloads [size] bytes of a resource from [start] on its own thread, while another one reads what has arrived.
 *
 * @param request asks for the bytes `[start, endInclusive]`.
 */
internal class ResourcePart(
    val start: Long,
    val size: Int,
    private val request: (start: Long, endInclusive: Long) -> PartRequest,
) : Runnable {

    private val lock = ReentrantLock()
    private val changed = lock.newCondition()
    private var bytes: ByteArray? = null
    private var filled = 0
    private var failure: IOException? = null

    @Volatile
    private var isCancelled = false

    @Volatile
    private var current: PartRequest? = null

    override fun run() {
        var attempts = 0
        while (true) {
            try {
                return download()
            } catch (e: Exception) {
                if (isCancelled || ++attempts == MAX_ATTEMPTS) {
                    return fail(e as? IOException ?: IOException(e))
                }
            }
        }
    }

    /** Goes on after what a failed attempt already downloaded. */
    private fun download() {
        if (isCancelled) return
        val target = bytes ?: ByteArray(size).also { lock.withLock { bytes = it } }
        val partRequest = request(start + filled, start + size - 1)
        current = partRequest
        // Cancelled before there was a request to cancel
        if (isCancelled) return partRequest.cancel()
        partRequest.open().use { stream ->
            while (filled < size) {
                val read = stream.read(target, filled, size - filled)
                if (read == -1) throw IOException("The part at $start ended after $filled bytes")
                lock.withLock {
                    filled += read
                    changed.signalAll()
                }
            }
        }
    }

    private fun fail(cause: IOException) = lock.withLock {
        failure = cause
        changed.signalAll()
    }

    /**
     * Waits until there are bytes after the first [from] ones.
     *
     * @throws IOException when they can't be downloaded.
     */
    fun awaitBytes(from: Int = 0): Int = lock.withLock {
        while (filled <= from) {
            failure?.let { throw IOException("Couldn't download the part at $start", it) }
            changed.await()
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
        current?.cancel()
        // It may still be waiting for a thread, and then nothing else would tell its reader.
        fail(IOException("The part at $start was cancelled"))
    }

    private companion object {
        const val MAX_ATTEMPTS = 2
    }
}
