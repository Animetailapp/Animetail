package eu.kanade.tachiyomi.data.watchparty.connection

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.FilterOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException

@Timeout(30)
class SecureChannelTest {
    private val keys = RoomKeys.generate()
    private val listener = ServerSocket(0, 1, InetAddress.getLoopbackAddress())
    private val guestSocket = Socket(listener.inetAddress, listener.localPort)
    private val hostSocket = listener.accept()
    private val opened = listOf<Closeable>(guestSocket, hostSocket, listener)
    private val message = "hello".toByteArray()

    @AfterEach
    fun close() = opened.forEach(Closeable::close)

    private fun channels(
        guestInput: InputStream = guestSocket.getInputStream(),
        guestOutput: OutputStream = guestSocket.getOutputStream(),
        guestKey: ByteArray = ByteArray(0),
        hostKey: ByteArray = ByteArray(0),
    ): Pair<SecureChannel, SecureChannel> {
        val host = CompletableFuture.supplyAsync {
            SecureChannel.accept(
                hostSocket.getInputStream(),
                hostSocket.getOutputStream(),
                keys,
                hostKey,
                hostSocket,
            )
        }
        val guest = SecureChannel.join(guestInput, guestOutput, keys.roomId, guestKey, guestSocket)
        return guest to try {
            host.get()
        } catch (e: ExecutionException) {
            throw e.cause ?: e
        }
    }

    @Test
    fun `both ends understand each other`() {
        val (guest, host) = channels()
        guest.send(message)
        assertArrayEquals(message, host.receive())
        host.send(message)
        assertArrayEquals(message, guest.receive())
    }

    @Test
    fun `the host sends nothing until the other end proves that it knows the password`() {
        val (guest, host) = channels(guestKey = byteArrayOf(1), hostKey = byteArrayOf(2))
        assertThrows(IOException::class.java) { host.send(message) }
        guest.send(message)
        assertThrows(IOException::class.java) { host.receive() }
        assertThrows(IOException::class.java) { host.send(message) }
        assertThrows(WrongPasswordException::class.java) { guest.receive() }
    }

    @Test
    fun `nobody in between can put a key of its own in the answer of the host`() {
        val other = RoomKeys.generate().publicKey
        val changed = ChangedInput(guestSocket.getInputStream()) { answer ->
            other.copyInto(answer, START_BYTES + KEY_BYTES)
        }
        val (guest, host) = channels(guestInput = changed)
        guest.send(message)
        assertThrows(IOException::class.java) { host.receive() }
    }

    @Test
    fun `each connection of a room has other keys`() {
        fun recorded(): ByteArray {
            val sent = ByteArrayOutputStream()
            ServerSocket(0, 1, listener.inetAddress).use { server ->
                Socket(server.inetAddress, server.localPort).use { guest ->
                    server.accept().use { host ->
                        val accepted = CompletableFuture.supplyAsync {
                            SecureChannel.accept(host.getInputStream(), sent, keys, ByteArray(0), host)
                        }
                        greet(guest.getOutputStream())
                        accepted.get()
                    }
                }
            }
            return sent.toByteArray()
        }
        val first = recorded()
        val second = recorded()
        val roomKey = START_BYTES until START_BYTES + KEY_BYTES
        val connectionKey = START_BYTES + KEY_BYTES until START_BYTES + 2 * KEY_BYTES
        assertTrue(first.sliceArray(roomKey).contentEquals(second.sliceArray(roomKey)))
        assertFalse(first.sliceArray(connectionKey).contentEquals(second.sliceArray(connectionKey)))
    }

    @Test
    fun `a repeated or changed message closes the connection`() {
        listOf<(ByteArray) -> ByteArray>(
            { it },
            { it.clone().also { bytes -> bytes[bytes.lastIndex] = (bytes.last() + 1).toByte() } },
        ).forEach { forge ->
            SecureChannelTest().run {
                val sent = ByteArrayOutputStream()
                val output = guestSocket.getOutputStream()
                val (guest, host) = channels(guestOutput = CopyingOutput(output, sent))
                sent.reset()
                guest.send(message)
                host.receive()
                output.write(forge(sent.toByteArray()))
                assertThrows(IOException::class.java) { host.receive() }
                assertTrue(hostSocket.isClosed)
                close()
            }
        }
    }

    private class CopyingOutput(private val output: OutputStream, private val copy: OutputStream) : OutputStream() {
        override fun write(byte: Int) = write(byteArrayOf(byte.toByte()))

        override fun write(bytes: ByteArray, offset: Int, length: Int) {
            copy.write(bytes, offset, length)
            output.write(bytes, offset, length)
        }
    }

    /** Changes the answer of the host, and leaves the rest as it comes. */
    private class ChangedInput(private val input: InputStream, private val change: (ByteArray) -> ByteArray) :
        InputStream() {
        private val answer by lazy {
            ByteArrayInputStream(change(ByteArray(ANSWER_BYTES).also { DataInputStream(input).readFully(it) }))
        }

        override fun read(): Int = if (answer.available() > 0) answer.read() else input.read()
    }

    /** What whoever joins says first. */
    private fun greet(output: OutputStream) = DataOutputStream(output).run {
        writeInt(0x41_4E_57_50)
        writeByte(2)
        write(RoomKeys.generate().publicKey)
        write(ByteArray(NONCE_BYTES))
    }

    private companion object {
        const val START_BYTES = 5
        const val KEY_BYTES = 91
        const val NONCE_BYTES = 16
        const val ANSWER_BYTES = START_BYTES + 2 * KEY_BYTES + NONCE_BYTES
    }

    @Test
    fun `a message that is too long isn't sent and the next ones still arrive`() {
        val (guest, host) = channels()
        assertThrows(IOException::class.java) { guest.send(ByteArray(SecureChannel.MAX_MESSAGE_BYTES + 1)) }
        guest.send(message)
        assertArrayEquals(message, host.receive())
        val longest = ByteArray(SecureChannel.MAX_MESSAGE_BYTES)
        guest.send(longest)
        assertArrayEquals(longest, host.receive())
    }

    @Test
    fun `the connection is closed when a message can only be sent in part`() {
        var isBroken = false
        val output = object : FilterOutputStream(guestSocket.getOutputStream()) {
            override fun flush() = if (isBroken) throw IOException("Broken") else super.flush()
        }
        val (guest, _) = channels(guestOutput = output)
        isBroken = true
        assertThrows(IOException::class.java) { guest.send(message) }
        assertTrue(guestSocket.isClosed)
    }
}
