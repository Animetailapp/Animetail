package eu.kanade.tachiyomi.data.watchparty.connection

import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import java.io.BufferedOutputStream
import java.io.Closeable
import java.io.IOException
import java.io.OutputStream
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * A connection through the server that joins devices of different networks, which only sees encrypted bytes.
 *
 * It has its own client, so neither the cookies of the sources nor what identifies the app are sent.
 */
internal class RelayStream private constructor() : WebSocketListener(), Closeable {
    private val received = ReceivedBytes(SILENCE_TIMEOUT_MILLIS)
    private val opened = CompletableFuture<Unit>()
    private lateinit var socket: WebSocket

    /** What the server itself says, which is never encrypted and only the host gets. */
    private val notices = LinkedBlockingQueue<String>()

    override fun onOpen(webSocket: WebSocket, response: Response) {
        opened.complete(Unit)
    }

    override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
        received.add(bytes.toByteArray())
    }

    override fun onMessage(webSocket: WebSocket, text: String) {
        notices.add(text)
    }

    override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
        webSocket.close(NORMAL, null)
        end()
    }

    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
        opened.completeExceptionally(t)
        end()
    }

    private fun end() {
        received.end()
        notices.add(ENDED)
    }

    /** @return null once the server isn't connected any more. */
    fun nextNotice(): String? = notices.take().takeIf { it != ENDED }

    /** Tells the server itself something, instead of who is at the other end. */
    fun tell(notice: String) {
        socket.send(notice)
    }

    fun toRoomStream() = RoomStream(received, BufferedOutputStream(Output(), FRAME_BYTES), isDirect = false, this)

    override fun close() {
        if (!socket.close(NORMAL, null)) socket.cancel()
        end()
    }

    private inner class Output : OutputStream() {
        override fun write(byte: Int) = write(byteArrayOf(byte.toByte()), 0, 1)

        override fun write(bytes: ByteArray, offset: Int, length: Int) {
            if (!socket.send(bytes.toByteString(offset, length))) throw IOException("The server isn't connected")
        }
    }

    companion object {
        private const val NORMAL = 1000
        private const val FRAME_BYTES = 32 * 1024
        private const val OPENING_TIMEOUT_SECONDS = 12L
        private const val PING_SECONDS = 10L

        /** Participants ping less through a server, see [RoomClient.isDirect]. */
        private const val SILENCE_TIMEOUT_MILLIS = 150_000
        private const val ENDED = "ended"

        private val client by lazy {
            OkHttpClient.Builder().pingInterval(PING_SECONDS, TimeUnit.SECONDS).build()
        }

        /**
         * Blocks until it's connected.
         *
         * @throws IOException when it can't be reached.
         */
        fun open(server: Relay, path: String, headers: Headers = Headers.headersOf()): RelayStream {
            val request = Request.Builder().url("${server.address}/v1/$path")
                .headers(server.headers.newBuilder().addAll(headers).build())
                .build()
            val stream = RelayStream()
            stream.socket = client.newWebSocket(request, stream)
            try {
                stream.opened.get(OPENING_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            } catch (e: ExecutionException) {
                throw IOException("The server can't be reached", e)
            } catch (e: TimeoutException) {
                stream.socket.cancel()
                throw IOException("The server takes too long", e)
            } catch (e: InterruptedException) {
                stream.socket.cancel()
                throw e
            }
            return stream
        }
    }
}
