package eu.kanade.tachiyomi.data.watchparty.connection.direct

import kotlinx.serialization.Serializable
import logcat.LogPriority
import okio.ByteString.Companion.encodeUtf8
import tachiyomi.core.common.util.system.logcat
import java.io.Closeable
import java.io.IOException
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.ByteBuffer
import java.nio.channels.ClosedSelectorException
import java.nio.channels.DatagramChannel
import java.nio.channels.SelectionKey
import java.nio.channels.Selector
import java.security.SecureRandom
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlin.concurrent.thread

/**
 * How the rest of the internet sees a device.
 *
 * @param changesPort its network uses another port for each destination, as most mobile ones do, so [port] is no use to
 * reach it.
 */
@Serializable
internal data class PublicAddress(val host: String, val port: Int, val changesPort: Boolean)

/**
 * Connects two devices when the network of one of them changes the port for each destination, which WebRTC can't do.
 *
 * That device sends from many ports at once and the other one tries random ones, so soon one of each match, as with
 * birthdays. What WebRTC sends to [candidate], which is in this same device, then goes out through them.
 */
internal class PortSearch private constructor(
    private val localAddress: InetAddress,
    private val first: DatagramChannel,
    val ownAddress: PublicAddress,
) : Closeable {
    private val selector = Selector.open()
    private val inside = DatagramChannel.open().also { it.bind(InetSocketAddress(localAddress, 0)) }
    private val packet = ByteBuffer.allocate(MAX_PACKET_BYTES)
    private val random = SecureRandom()
    private val known = mutableSetOf<InetSocketAddress>()
    private var outside = listOf(first)
    private var webRtc: InetSocketAddress? = null
    private var webRtcSentAt = 0L
    private var route: Route? = null

    private class Route(val channel: DatagramChannel, val address: InetSocketAddress)

    /** Where WebRTC has to be told that the other device is. Null once closed. */
    val candidate: String?
        get() = if (inside.isOpen) {
            "candidate:1 1 udp 1 ${localAddress.hostAddress} ${inside.socket().localPort} typ host"
        } else {
            null
        }

    /** Whether it can help, which is when only one of the networks changes the port. */
    fun isUsefulFor(other: PublicAddress) = ownAddress.changesPort != other.changesPort

    /** @param secret only known by both devices, to tell the other one from anyone else. */
    fun start(other: PublicAddress, secret: String) {
        thread(name = "watch-party-ports", isDaemon = true) {
            try {
                if (ownAddress.changesPort) outside = outside + List(PORTS - 1) { DatagramChannel.open() }
                (outside + inside).forEach { it.configureBlocking(false).register(selector, SelectionKey.OP_READ) }
                run(InetAddress.getByName(other.host), other.port, "port $secret".encodeUtf8().sha256().toByteArray())
            } catch (e: IOException) {
                logcat(LogPriority.DEBUG, e) { "The search of a port ended" }
            } catch (_: ClosedSelectorException) {
                // Closed
            } finally {
                (outside + inside).forEach(DatagramChannel::close)
            }
        }
    }

    private fun run(host: InetAddress, port: Int, greeting: ByteArray) {
        val startedAt = System.nanoTime()
        var nextAt = 0L
        var foundAt: Long? = null
        while (selector.isOpen) {
            selector.select(STEP_MILLIS)
            selector.selectedKeys().forEach { receive(it.channel() as DatagramChannel, host, greeting) }
            selector.selectedKeys().clear()

            val now = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt)
            val found = route
            if (found != null && foundAt == null) {
                foundAt = now
                nextAt = now
                logcat(LogPriority.DEBUG) { "A port was found in $now ms" }
            }
            val isOver = now > (foundAt?.plus(CONFIRMING_MILLIS) ?: SEARCHING_MILLIS)
            if (isOver && found == null) return
            if (isOver && outside.size > 1) keepOnly(found!!.channel)
            if (isOver || now < nextAt) continue
            nextAt = now + when {
                // The other device may still be searching.
                found != null -> CONFIRMING_STEP_MILLIS.also { send(found.channel, greeting, found.address) }

                ownAddress.changesPort -> OPENING_STEP_MILLIS.also {
                    outside.forEach { send(it, greeting, InetSocketAddress(host, port)) }
                }

                else -> STEP_MILLIS.also {
                    repeat(TRIES_PER_STEP) { send(first, greeting, InetSocketAddress(host, randomPort())) }
                }
            }
        }
    }

    private fun receive(channel: DatagramChannel, host: InetAddress, greeting: ByteArray) {
        while (channel.isOpen) {
            packet.clear()
            val sender = try {
                channel.receive(packet) as InetSocketAddress? ?: return
            } catch (_: IOException) {
                // A port that nobody listens to answers with an error, which is what most of them do.
                return
            }
            packet.flip()
            if (channel === inside) {
                if (isWebRtc(sender)) route?.let { send(it.channel, packet, it.address) }
            } else if (sender.address == host) {
                val isGreeting = packet == ByteBuffer.wrap(greeting)
                if (isGreeting) known += sender
                if (sender !in known) continue
                route = Route(channel, sender)
                if (!isGreeting) webRtc?.let { send(inside, packet, it) }
            }
        }
    }

    /**
     * WebRTC tries from each address of this device, and expects each answer in the one that asked. As they can't be told
     * apart at the other end, only one goes on, until it stops sending.
     */
    private fun isWebRtc(sender: InetSocketAddress): Boolean {
        val now = System.nanoTime()
        val isFree = webRtc == null || now - webRtcSentAt > TimeUnit.MILLISECONDS.toNanos(WEBRTC_SILENCE_MILLIS)
        if (sender != webRtc && !isFree) return false
        webRtc = sender
        webRtcSentAt = now
        return true
    }

    private fun keepOnly(channel: DatagramChannel) {
        outside.forEach { if (it !== channel) it.close() }
        outside = listOf(channel)
    }

    private fun randomPort() = FIRST_PORT + random.nextInt(LAST_PORT - FIRST_PORT + 1)

    private fun send(channel: DatagramChannel, bytes: ByteArray, address: InetSocketAddress) =
        send(channel, ByteBuffer.wrap(bytes), address)

    private fun send(channel: DatagramChannel, bytes: ByteBuffer, address: InetSocketAddress) {
        try {
            channel.send(bytes, address)
        } catch (_: IOException) {
            // Like any lost packet
        }
    }

    override fun close() {
        selector.close()
        // Before starting there is no thread to close them.
        first.close()
        inside.close()
    }

    companion object {
        // Mobile carriers limit how many each person can have open.
        private const val PORTS = 128
        private const val TRIES_PER_STEP = 6
        private const val STEP_MILLIS = 25L
        private const val OPENING_STEP_MILLIS = 3_000L
        private const val SEARCHING_MILLIS = 14_000L
        private const val CONFIRMING_MILLIS = 3_000L
        private const val CONFIRMING_STEP_MILLIS = 200L
        private const val FIRST_PORT = 1_024
        private const val LAST_PORT = 65_535
        private const val MAX_PACKET_BYTES = 2_048
        private const val RESOLVING_SECONDS = 4L
        private const val WEBRTC_SILENCE_MILLIS = 5_000L

        /**
         * Finds out how the network of this device works.
         *
         * @param servers at least two that tell the address they see, see [AddressServer].
         * @return null when there is no IPv4 or the servers don't answer.
         */
        fun prepare(servers: List<AddressServer>): PortSearch? {
            val channel = DatagramChannel.open()
            return try {
                channel.bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), 0))
                val addresses = servers.map(AddressServer::resolve).map { it.get(RESOLVING_SECONDS, TimeUnit.SECONDS) }
                val seen = addresses.mapNotNull { AddressServer.ask(channel.socket(), it) }
                if (seen.size < 2) throw IOException("The servers don't tell the address of this device")
                val changesPort = seen.distinct().size > 1
                val own = PublicAddress(seen.first().address.hostAddress!!, seen.first().port, changesPort)
                PortSearch(localAddress(addresses.first()), channel, own)
            } catch (e: IOException) {
                unavailable(channel, e)
            } catch (e: ExecutionException) {
                unavailable(channel, e)
            } catch (e: TimeoutException) {
                unavailable(channel, e)
            }
        }

        private fun unavailable(channel: DatagramChannel, cause: Exception): PortSearch? {
            logcat(LogPriority.DEBUG) { "Ports can't be searched in this network: $cause" }
            channel.close()
            return null
        }

        /** The one of the network in use. Connecting this kind of socket doesn't send anything. */
        private fun localAddress(server: InetSocketAddress): InetAddress = DatagramSocket().use {
            it.connect(server)
            it.localAddress
        }
    }
}
