package eu.kanade.tachiyomi.data.watchparty.connection

import eu.kanade.tachiyomi.data.watchparty.room.ParticipantMessage
import eu.kanade.tachiyomi.data.watchparty.room.WatchPartyCodec
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.Closeable
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.thread

/**
 * Brings the video servers of the host to this device, encrypted like everything else in the room.
 *
 * They are at [VIDEO_ADDRESS] in both devices and at the same ports, so the links inside playlists work as they are.
 */
internal class VideoTunnel(
    private val openStream: () -> RoomStream,
    private val roomId: String,
    private val accessKey: ByteArray,
    private val participantId: String,
    private val rejoinToken: () -> String?,
    private val address: String = VIDEO_ADDRESS,
) : Closeable {
    private val servers = ConcurrentHashMap<Int, ServerSocket>()
    private val players = ConcurrentHashMap.newKeySet<Socket>()

    @Volatile
    private var isClosed = false

    /** @throws IOException when the port is taken. */
    fun open(port: Int) {
        if (servers.containsKey(port)) return
        if (servers.size >= MAX_PORTS) throw IOException("The host uses too many ports")
        val server = ServerSocket()
        server.reuseAddress = true
        try {
            server.bind(InetSocketAddress(InetAddress.getByName(address), port))
        } catch (e: IOException) {
            server.close()
            throw e
        }
        servers[port] = server
        thread(name = "watch-party-video", isDaemon = true) {
            while (!server.isClosed) {
                val player = try {
                    server.accept()
                } catch (_: IOException) {
                    break
                }
                thread(name = "watch-party-video-in", isDaemon = true) { connect(player, port) }
            }
        }
    }

    private fun connect(player: Socket, port: Int): Unit = player.use {
        try {
            openStream().use { stream ->
                players += player
                if (isClosed) return
                val channel = SecureChannel.join(stream.input, stream.output, roomId, accessKey, stream)
                val token = rejoinToken() ?: return
                channel.send(WatchPartyCodec.encode(ParticipantMessage.OpenVideo(participantId, token, port)))
                stream.allowQuiet()
                channel.pipe(player)
            }
        } catch (e: IOException) {
            logcat(LogPriority.DEBUG, e) { "The video of the host was cut" }
        } finally {
            players -= player
        }
    }

    override fun close() {
        isClosed = true
        servers.values.forEach(ServerSocket::close)
        servers.clear()
        players.forEach(Socket::close)
    }

    companion object {
        /** Only reachable from inside each device, and away from the servers other apps have at 127.0.0.1. */
        const val VIDEO_ADDRESS = "127.77.0.1"
        private const val MAX_PORTS = 4
    }
}

private const val PIPE_BYTES = 32 * 1024

/** Passes everything between this channel and [socket] until either ends, which closes both. */
internal fun SecureChannel.pipe(socket: Socket) {
    fun closeBoth() {
        socket.close()
        close()
    }
    thread(name = "watch-party-video-out", isDaemon = true) {
        try {
            val output = socket.getOutputStream()
            while (true) output.write(receive())
        } catch (_: IOException) {
            // Either end is done
        } finally {
            closeBoth()
        }
    }
    try {
        val input = socket.getInputStream()
        val buffer = ByteArray(PIPE_BYTES)
        while (true) {
            val count = input.read(buffer)
            if (count == -1) break
            send(buffer.copyOf(count))
        }
    } catch (_: IOException) {
        // Either end is done
    } finally {
        closeBoth()
    }
}
