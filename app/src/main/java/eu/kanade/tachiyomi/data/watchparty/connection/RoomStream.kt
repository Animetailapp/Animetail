package eu.kanade.tachiyomi.data.watchparty.connection

import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket

/**
 * The bytes that go between two devices, before being encrypted.
 *
 * @param isDirect there is no server in between, so it can also carry videos.
 * @param address of the other device, null when it isn't known, like through a server.
 */
class RoomStream(
    val input: InputStream,
    val output: OutputStream,
    val isDirect: Boolean,
    private val connection: Closeable,
    val address: String? = null,
    private val onQuietAllowed: () -> Unit = {},
) : Closeable by connection {

    /** Stops taking silence for a lost connection, as a paused video doesn't send anything. */
    fun allowQuiet() = onQuietAllowed()

    companion object {
        /** Participants ping every few seconds, so a connection that is silent for longer than this is lost. */
        const val SILENCE_TIMEOUT_MILLIS = 12_000

        fun of(socket: Socket): RoomStream {
            socket.tcpNoDelay = true
            socket.keepAlive = true
            socket.soTimeout = SILENCE_TIMEOUT_MILLIS
            return RoomStream(
                input = socket.getInputStream(),
                output = socket.getOutputStream(),
                isDirect = true,
                connection = socket,
                address = socket.inetAddress?.hostAddress,
                onQuietAllowed = { socket.soTimeout = 0 },
            )
        }

        /** @throws IOException when nobody answers there. */
        fun connect(address: LanAddress, timeoutMillis: Int): RoomStream {
            val socket = Socket()
            try {
                socket.connect(InetSocketAddress(address.host, address.port), timeoutMillis)
                return of(socket)
            } catch (e: IOException) {
                socket.close()
                throw e
            }
        }
    }
}
