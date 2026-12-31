package eu.kanade.tachiyomi.data.watchparty.connection

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import java.io.DataInputStream
import java.io.IOException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.random.Random
import kotlin.system.measureTimeMillis

@Timeout(40)
class PacketStreamTest {
    private val network = Executors.newSingleThreadScheduledExecutor()
    private val passed = AtomicInteger()
    private val random = Random(7)

    @Volatile
    private var isCut = false
    private lateinit var ana: PacketStream
    private lateinit var luis: PacketStream

    private fun connect(lost: Double = 0.0, repeated: Double = 0.0, maxDelay: Long = 20) {
        fun passTo(target: () -> PacketStream) = passed@{ packet: ByteArray, _: Boolean ->
            passed.incrementAndGet()
            if (isCut) return@passed
            val copies = if (random.nextDouble() < repeated) 2 else 1
            if (random.nextDouble() >= lost) {
                repeat(copies) {
                    network.schedule({ target().receive(packet) }, random.nextLong(maxDelay), TimeUnit.MILLISECONDS)
                }
            }
        }
        ana = PacketStream(passTo { luis })
        luis = PacketStream(passTo { ana })
    }

    @AfterEach
    fun stop() {
        ana.close()
        luis.close()
        network.shutdownNow()
    }

    private fun RoomStream.write(bytes: ByteArray) {
        output.write(bytes)
        output.flush()
    }

    @Test
    fun `everything arrives in order although packets are lost, repeated and disordered`() {
        connect(lost = 0.3, repeated = 0.3, maxDelay = 300)
        val sent = random.nextBytes(120_000)
        ana.toRoomStream().write(sent)
        val received = ByteArray(sent.size).also(DataInputStream(luis.toRoomStream().input)::readFully)
        assertArrayEquals(sent, received)
    }

    @Test
    fun `messages of the same moment share a packet`() {
        connect()
        val stream = ana.toRoomStream()
        repeat(30) { stream.write(byteArrayOf(it.toByte())) }
        val received = ByteArray(30).also(DataInputStream(luis.toRoomStream().input)::readFully)
        assertEquals((0 until 30).toList(), received.map(Byte::toInt))
        assertTrue(passed.get() < 5, "${passed.get()} packets")
    }

    @Test
    fun `leaving is told to the other device`() {
        connect()
        ana.toRoomStream().write(byteArrayOf(1))
        val input = luis.toRoomStream().input
        assertEquals(1, input.read())
        ana.close()
        assertEquals(-1, input.read())
    }

    @Test
    fun `the last message arrives although leaving gets there before`() {
        repeat(10) {
            connect(maxDelay = 300)
            val input = luis.toRoomStream().input
            ana.toRoomStream().write(byteArrayOf(1, 2))
            ana.close()
            assertArrayEquals(byteArrayOf(1, 2), input.readBytes())
        }
    }

    @Test
    fun `the last message is repeated when it's lost`() {
        connect(lost = 0.4, maxDelay = 100)
        val input = luis.toRoomStream().input
        ana.toRoomStream().write(byteArrayOf(1))
        ana.close()
        assertEquals(1, input.read())
    }

    @Test
    fun `new messages don't wait for long after a cut`() {
        connect()
        val stream = ana.toRoomStream()
        val input = DataInputStream(luis.toRoomStream().input)
        isCut = true
        repeat(10) {
            stream.write(byteArrayOf(it.toByte()))
            Thread.sleep(1_200)
        }
        isCut = false
        input.readFully(ByteArray(10))
        val waited = measureTimeMillis {
            stream.write(byteArrayOf(10))
            assertEquals(10, input.read())
        }
        assertTrue(waited < 5_000, "$waited ms")
    }

    @Test
    fun `someone who isn't there is noticed`() {
        connect(lost = 1.0)
        assertThrows(IOException::class.java, ana::awaitAnswer)
    }
}
