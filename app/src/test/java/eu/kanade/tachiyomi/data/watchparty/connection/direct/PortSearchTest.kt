package eu.kanade.tachiyomi.data.watchparty.connection.direct

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.Closeable
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.nio.ByteBuffer
import kotlin.concurrent.thread

class PortSearchTest {
    private val opened = mutableListOf<Closeable>()

    @AfterEach
    fun close() = opened.forEach(Closeable::close)

    @Test
    fun `a network that changes the port is told apart`() {
        val still = prepare(portShift = 0)
        val changing = prepare(portShift = 7)
        assertFalse(still.ownAddress.changesPort)
        assertTrue(changing.ownAddress.changesPort)
        assertTrue(still.isUsefulFor(changing.ownAddress))
        assertFalse(still.isUsefulFor(still.ownAddress))
    }

    @Test
    fun `what enters by one end leaves by the other`() {
        val still = prepare(portShift = 0)
        val changing = prepare(portShift = 7)
        val ana = device()
        val luis = device()
        still.start(changing.ownAddress, "secret")
        changing.start(still.ownAddress, "secret")
        assertEquals("hello", exchange(ana, still, luis, changing, "hello"))
        assertEquals("welcome", exchange(luis, changing, ana, still, "welcome"))
    }

    @Test
    fun `the answers go to the address that asked, although others try too`() {
        val still = prepare(portShift = 0)
        val changing = prepare(portShift = 7)
        val ana = device()
        val anaElsewhere = device()
        val luis = device()
        still.start(changing.ownAddress, "secret")
        changing.start(still.ownAddress, "secret")
        assertEquals("hello", exchange(ana, still, luis, changing, "hello"))
        repeat(3) { anaElsewhere.sendTo(still, "me too") }
        luis.sendTo(changing, "for ana")
        ana.soTimeout = 2_000
        val received = generateSequence {
            DatagramPacket(ByteArray(100), 100).also(ana::receive).let { String(it.data, 0, it.length) }
        }
        assertEquals("for ana", received.first { it != "known" })
    }

    @Test
    fun `someone without the secret isn't let through`() {
        val still = prepare(portShift = 0)
        val stranger = prepare(portShift = 7)
        val ana = device()
        val other = device()
        still.start(stranger.ownAddress, "secret")
        stranger.start(still.ownAddress, "another")
        assertNull(exchange(other, stranger, ana, still, "hello", tries = 5))
    }

    @Test
    fun `an answer to another question is ignored`() {
        val id = ByteArray(12) { it.toByte() }
        val answer = answer(id, InetSocketAddress(InetAddress.getByName("203.0.113.9"), 41_000))
        assertEquals("203.0.113.9:41000", AddressServer.parseAnswer(answer, id)?.let { "${it.hostString}:${it.port}" })
        assertNull(AddressServer.parseAnswer(answer, ByteArray(12)))
        assertNull(AddressServer.parseAnswer(answer.copyOf(26), id))
    }

    private fun prepare(portShift: Int): PortSearch {
        val servers = listOf(0, portShift).map { shift ->
            val socket = device()
            thread(isDaemon = true) {
                runCatching {
                    while (true) {
                        val question = DatagramPacket(ByteArray(100), 100).also(socket::receive)
                        val seen = InetSocketAddress(question.address, question.port + shift)
                        val answer = answer(question.data.copyOfRange(8, 20), seen)
                        socket.send(DatagramPacket(answer, answer.size, question.socketAddress))
                    }
                }
            }
            AddressServer("127.0.0.1", socket.localPort)
        }
        return PortSearch.prepare(servers)!!.also(opened::add)
    }

    private fun answer(id: ByteArray, seen: InetSocketAddress): ByteArray = ByteBuffer.allocate(32)
        .putShort(0x0101).putShort(12).putInt(COOKIE).put(id)
        .putShort(0x0020).putShort(8).putShort(1)
        .putShort((seen.port xor (COOKIE ushr 16)).toShort())
        .putInt(ByteBuffer.wrap(seen.address.address).int xor COOKIE)
        .array()

    private fun device() = DatagramSocket(0, InetAddress.getByName("127.0.0.1")).also(opened::add)

    /** Sends until it arrives, as WebRTC does, also from the receiver so its end is known. */
    private fun exchange(
        from: DatagramSocket,
        entrance: PortSearch,
        to: DatagramSocket,
        exit: PortSearch,
        text: String,
        tries: Int = 50,
    ): String? {
        to.soTimeout = 100
        repeat(tries) {
            to.sendTo(exit, "known")
            from.sendTo(entrance, text)
            try {
                while (true) {
                    val packet = DatagramPacket(ByteArray(100), 100).also(to::receive)
                    val received = String(packet.data, 0, packet.length)
                    if (received == text) return received
                }
            } catch (_: SocketTimeoutException) {
                // Not connected yet
            }
        }
        return null
    }

    private fun DatagramSocket.sendTo(search: PortSearch, text: String) {
        val port = search.candidate!!.split(" ")[5].toInt()
        send(DatagramPacket(text.toByteArray(), text.length, InetAddress.getByName("127.0.0.1"), port))
    }

    private companion object {
        const val COOKIE = 0x2112A442
    }
}
