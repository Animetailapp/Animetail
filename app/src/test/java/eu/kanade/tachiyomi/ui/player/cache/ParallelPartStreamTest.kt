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
import java.io.SequenceInputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random

class ParallelPartStreamTest {

    private val content = Random(1).nextBytes(6 * 1024 * 1024)
    private val executor = Executors.newFixedThreadPool(ParallelPartStream.CONNECTIONS)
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
        inherited: List<ResourcePart> = emptyList(),
        beforePart: (Long) -> Unit = {},
    ) = ParallelPartStream(
        source = source,
        offset = offset,
        length = content.size.toLong(),
        executor = executor,
        requestPart = { start, end ->
            partStarts += start
            object : PartRequest {
                override fun open(): InputStream {
                    beforePart(start)
                    if (partFails(start)) throw IOException("Refused")
                    return content.inputStream(start.toInt(), (end - start + 1).toInt())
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
        inherited = inherited,
        nanoTime = { now },
    )

    private fun contentFrom(offset: Long) = content.copyOfRange(offset.toInt(), content.size)

    @Test
    fun `a slow host is read over several connections to the end`() {
        val read = stream(offset = 1000, nanosPerRead = SLOW).use { it.readBytes() }

        assertArrayEquals(contentFrom(1000), read)
        assertTrue(partStarts.max() > 5 * 1024 * 1024)
        assertTrue(reopenedAt.isEmpty())
    }

    @Test
    fun `a host that gets slow after a fast start is read over several connections`() {
        val slowsDown = object : InputStream() {
            private val fast = connection(offset = 0, nanosPerRead = 0)
            private var served = 0

            override fun read(): Int = fast.read()

            override fun read(buffer: ByteArray, off: Int, len: Int): Int {
                now += if (served < 2 * 1024 * 1024) FAST else SLOW
                return fast.read(buffer, off, len).also { served += it }
            }
        }

        val read = stream(offset = 0, nanosPerRead = FAST, source = slowsDown).use { it.readBytes() }

        assertArrayEquals(content, read)
        assertTrue(partStarts.min() >= 2 * 1024 * 1024)
        assertTrue(reopenedAt.isEmpty())
    }

    @Test
    fun `a part that fails once is asked for again`() {
        val failed = ConcurrentHashMap.newKeySet<Long>()
        val read = stream(
            offset = 0,
            nanosPerRead = SLOW,
            partFails = failed::add,
        ).use { it.readBytes() }

        assertArrayEquals(content, read)
        assertTrue(failed.isNotEmpty())
        assertTrue(reopenedAt.isEmpty())
    }

    @Test
    fun `a host that starts at 400 KB per second is read over several connections`() {
        val read = stream(offset = 0, nanosPerRead = 20_000_000L).use { it.readBytes() }

        assertArrayEquals(content, read)
        assertTrue(partStarts.isNotEmpty())
    }

    @Test
    fun `a fast host keeps its only connection`() {
        val read = stream(offset = 0, nanosPerRead = FAST).use { it.readBytes() }

        assertArrayEquals(content, read)
        assertTrue(partStarts.isEmpty())
        assertTrue(reopenedAt.isEmpty())
    }

    @Test
    fun `parts that are always refused end up in a single connection from there`() {
        val read = stream(offset = 0, nanosPerRead = SLOW, partFails = { it > 1024 * 1024 }).use { it.readBytes() }

        assertArrayEquals(content, read)
        assertEquals(partStarts.filter { it > 1024 * 1024 }.min(), reopenedAt.single())
        assertTrue(partStarts.size < 100)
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

        assertTrue(partStarts.isNotEmpty())
        assertTrue(cancelled.get() >= partStarts.size)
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
        assertTrue(start.handOver(Long.MAX_VALUE).isEmpty())

        val read = firstBytes + start.use { it.readBytes() }

        assertArrayEquals(content, read)
        assertEquals(1, reopenedAt.size)
    }

    @Test
    fun `what arrives of a part is handed out before it is complete`() {
        val gate = CountDownLatch(1)
        val part = ResourcePart(start = 0, size = 2000) { _, _ ->
            object : PartRequest {
                override fun open(): InputStream = SequenceInputStream(
                    content.inputStream(0, 1000),
                    object : InputStream() {
                        private val rest by lazy { gate.await().let { content.inputStream(1000, 1000) } }
                        override fun read(): Int = rest.read()
                    },
                )

                override fun cancel() = Unit
            }
        }
        part.downloadOn(executor)
        val buffer = ByteArray(2000)

        assertEquals(1000, part.read(0, buffer, 0, 2000))
        gate.countDown()
        var read = 1000
        while (read < 2000) read += part.read(read, buffer, read, 2000 - read)

        assertArrayEquals(content.copyOf(2000), buffer)
    }

    @Test
    fun `an attempt goes on after the bytes the failed one brought`() {
        val requested = ConcurrentLinkedQueue<Long>()
        val part = ResourcePart(start = 0, size = 2000) { start, _ ->
            requested += start
            object : PartRequest {
                override fun open(): InputStream = content.inputStream(start.toInt(), 1000)
                override fun cancel() = Unit
            }
        }
        part.downloadOn { it.run() }
        val buffer = ByteArray(2000)

        assertEquals(2000, part.read(0, buffer, 0, 2000))
        assertArrayEquals(content.copyOf(2000), buffer)
        assertEquals(listOf(0L, 1000L), requested.toList())
    }

    @Test
    fun `a newer request goes on with the parts of the older one`() {
        val older = stream(offset = 0, nanosPerRead = FAST, source = null)
        older.readNBytes(300 * 1024)
        val inherited = older.handOver(200 * 1024L)
        val inheritedStarts = inherited.map { it.start }.toSet()
        partStarts.clear()

        val read = stream(offset = 200 * 1024L, nanosPerRead = FAST, source = null, inherited = inherited)
            .use { it.readBytes() }

        assertArrayEquals(contentFrom(200 * 1024L), read)
        assertTrue(inheritedStarts.size > 4)
        assertTrue(partStarts.none { it in inheritedStarts })
        older.close()
    }

    @Test
    fun `another connection brings a part that got stuck`() {
        val stuck = CountDownLatch(1)
        val read = stream(offset = 0, nanosPerRead = FAST, source = null, beforePart = { start ->
            if (start == 0L && partStarts.count { it == 0L } == 1) stuck.await()
        }).use { it.readBytes() }
        stuck.countDown()

        assertArrayEquals(content, read)
        assertEquals(2, partStarts.count { it == 0L })
        assertTrue(reopenedAt.isEmpty())
    }

    private companion object {
        const val SLOW = 50_000_000L
        const val FAST = 1_000_000L
    }
}
