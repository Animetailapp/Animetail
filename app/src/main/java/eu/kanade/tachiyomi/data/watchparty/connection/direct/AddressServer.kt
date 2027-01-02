package eu.kanade.tachiyomi.data.watchparty.connection.direct

import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Future
import kotlin.concurrent.thread

/** A public STUN server, which only tells a device which address the others see it with. */
internal data class AddressServer(val host: String, val port: Int) {
    val url get() = "stun:$host:$port"

    /** Finds its IPv4 address without waiting for it, as a bad connection can take a minute to say that it can't. */
    fun resolve(): Future<InetSocketAddress> {
        val address = CompletableFuture<InetSocketAddress>()
        thread(name = "watch-party-address", isDaemon = true) {
            try {
                val ipv4 = InetAddress.getAllByName(host).firstOrNull { it is Inet4Address }
                address.complete(InetSocketAddress(ipv4 ?: throw IOException("$host has no IPv4"), port))
            } catch (e: IOException) {
                address.completeExceptionally(e)
            }
        }
        return address
    }

    companion object {
        private const val BINDING_REQUEST: Short = 0x0001
        private const val BINDING_ANSWER: Short = 0x0101
        private const val MAPPED_ADDRESS = 0x0020
        private const val IPV4 = 1
        private const val COOKIE = 0x2112A442
        private const val ID_BYTES = 12
        private const val HEADER_BYTES = 20
        private const val MAX_ANSWER_BYTES = 1_024
        private const val ANSWER_MILLIS = 700
        private const val TRIES = 3

        /** @return the IPv4 address and port that [server] sees [socket] with, or null without an answer. */
        fun ask(socket: DatagramSocket, server: InetSocketAddress): InetSocketAddress? {
            val id = ByteArray(ID_BYTES).also(SecureRandom()::nextBytes)
            val question = ByteBuffer.allocate(
                HEADER_BYTES,
            ).putShort(BINDING_REQUEST).putShort(0).putInt(COOKIE).put(id)
            val answer = DatagramPacket(ByteArray(MAX_ANSWER_BYTES), MAX_ANSWER_BYTES)
            val timeout = socket.soTimeout
            socket.soTimeout = ANSWER_MILLIS
            try {
                repeat(TRIES) {
                    socket.send(DatagramPacket(question.array(), HEADER_BYTES, server))
                    try {
                        socket.receive(answer)
                        parseAnswer(answer.data.copyOf(answer.length), id)?.let { seen -> return seen }
                    } catch (_: SocketTimeoutException) {
                        // Asked again
                    }
                }
                return null
            } catch (_: IOException) {
                return null
            } finally {
                socket.soTimeout = timeout
            }
        }

        /** Reads the address in the answer to the question with [id], which comes mixed with a fixed number. */
        fun parseAnswer(bytes: ByteArray, id: ByteArray): InetSocketAddress? {
            if (bytes.size < HEADER_BYTES) return null
            val answer = ByteBuffer.wrap(bytes)
            if (answer.short != BINDING_ANSWER) return null
            answer.short
            if (answer.int != COOKIE || !ByteArray(ID_BYTES).also(answer::get).contentEquals(id)) return null
            while (answer.remaining() >= 4) {
                val type = answer.short.toInt()
                val length = answer.short.toInt() and 0xFFFF
                val next = answer.position() + (length + 3) / 4 * 4
                if (length > answer.remaining()) return null
                if (type == MAPPED_ADDRESS && length == 8 && answer.short.toInt() == IPV4) {
                    val port = (answer.short.toInt() and 0xFFFF) xor (COOKIE ushr 16)
                    val host = ByteBuffer.allocate(4).putInt(answer.int xor COOKIE).array()
                    return InetSocketAddress(InetAddress.getByAddress(host), port)
                }
                if (next > answer.limit()) return null
                answer.position(next)
            }
            return null
        }
    }
}
