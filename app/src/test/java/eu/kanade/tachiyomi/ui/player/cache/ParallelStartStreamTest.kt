package eu.kanade.tachiyomi.ui.player.cache

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random

class ParallelStartStreamTest {

    private val content = Random(1).nextBytes(6 * 1024 * 1024)
    private val executor = Executors.newFixedThreadPool(ParallelStartStream.CONNECTIONS)
    private val partStarts = ConcurrentLinkedQueue<Long>()
    private val cancelled = AtomicInteger()
    private val reopenedAt = mutableListOf<Long>()
    private var now = 0L

    @AfterEach
    fun stopExecutor() {
        executor.shutdownNow()
    }

    private fun connection(offset: Long, nanosPerRead: Long): InputStream =
        object : FilterInputStream(content.inputStream(offset.toInt(), content.size - offset.toInt())) {
            override fun read(buffer: ByteArray, off: Int, len: Int): Int {
                now += nanosPerRead
                return super.read(buffer, off, minOf(len, 8 * 1024))
            }
        }

    private fun stream(
        offset: Long,
        nanosPerRead: Long,
        partFails: (Long) -> Boolean = { false },
        source: InputStream? = connection(offset, nanosPerRead),
    ) = ParallelStartStream(
        source = source,
        offset = offset,
        length = content.size.toLong(),
        executor = executor,
        requestPart = { start, end ->
            partStarts += start
            object : PartRequest {
                override fun readBytes(): ByteArray {
                    if (partFails(start)) throw IOException("Refused")
                    return content.copyOfRange(start.toInt(), end.toInt() + 1)
                }

                override fun cancel() {
                    cancelled.incrementAndGet()
                }
            }
        },
        reopen = { position ->
            reopenedAt += position
            connection(position, nanosPerRead)
        },
        nanoTime = { now },
    )

    private fun contentFrom(offset: Long) = content.copyOfRange(offset.toInt(), content.size)

    @Test
    fun `a slow host is read over several connections and then over one`() {
        val read = stream(offset = 1000, nanosPerRead = SLOW).use { it.readBytes() }

        assertArrayEquals(contentFrom(1000), read)
        assertEquals(32, partStarts.size)
        assertEquals(1, reopenedAt.size)
    }

    @Test
    fun `a host that starts at 400 KB per second is read over several connections`() {
        val read = stream(offset = 0, nanosPerRead = 20_000_000L).use { it.readBytes() }

        assertArrayEquals(content, read)
        assertEquals(32, partStarts.size)
    }

    @Test
    fun `a fast host keeps its only connection`() {
        val read = stream(offset = 0, nanosPerRead = FAST).use { it.readBytes() }

        assertArrayEquals(content, read)
        assertTrue(partStarts.isEmpty())
        assertTrue(reopenedAt.isEmpty())
    }

    @Test
    fun `a refused part goes on with a single connection from there`() {
        val read = stream(offset = 0, nanosPerRead = SLOW, partFails = { it > 1024 * 1024 }).use { it.readBytes() }

        assertArrayEquals(content, read)
        assertEquals(partStarts.filter { it > 1024 * 1024 }.min(), reopenedAt.single())
    }

    @Test
    fun `parts stop at the end of the resource`() {
        val offset = content.size - 700L * 1024
        val read = stream(offset, nanosPerRead = SLOW).use { it.readBytes() }

        assertArrayEquals(contentFrom(offset), read)
        assertTrue(reopenedAt.isEmpty())
    }

    @Test
    fun `closing cancels the parts that weren't read`() {
        stream(offset = 0, nanosPerRead = SLOW).use { it.readNBytes(100 * 1024) }

        assertEquals(32, cancelled.get())
    }

    @Test
    fun `a host known to be slow is read in parts from the first byte`() {
        val read = stream(offset = 1000, nanosPerRead = FAST, source = null).use {
            it.awaitFirstPart()
            it.readBytes()
        }

        assertArrayEquals(contentFrom(1000), read)
        assertEquals(1000L, partStarts.min())
    }

    @Test
    fun `a refused first part is reported before reading`() {
        stream(offset = 0, nanosPerRead = FAST, partFails = { true }, source = null).use {
            assertThrows(IOException::class.java) { it.awaitFirstPart() }
        }
    }

    @Test
    fun `yielding cancels the parts and goes on with a single connection`() {
        val start = stream(offset = 0, nanosPerRead = FAST, source = null)
        val firstBytes = start.readNBytes(1000)
        start.yieldConnections()

        val read = firstBytes + start.use { it.readBytes() }

        assertArrayEquals(content, read)
        assertTrue(cancelled.get() >= 32)
        assertEquals(1, reopenedAt.size)
    }

    private companion object {
        const val SLOW = 50_000_000L
        const val FAST = 1_000_000L
    }
}
