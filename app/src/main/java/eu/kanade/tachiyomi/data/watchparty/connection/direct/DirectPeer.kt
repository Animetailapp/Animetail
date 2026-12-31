package eu.kanade.tachiyomi.data.watchparty.connection.direct

import android.content.Context
import eu.kanade.tachiyomi.data.watchparty.connection.RoomStream
import logcat.LogPriority
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import tachiyomi.core.common.util.system.logcat
import java.io.Closeable
import java.io.IOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/** The devices couldn't reach each other, usually because of how one of their networks works. */
internal class NoDirectConnectionException : IOException("The networks don't let the devices connect directly")

/**
 * A connection between two devices of any network, without a server in between.
 *
 * It carries as many streams as needed, and closes once the last one does.
 *
 * @param portSearch another way of reaching the other device, for the networks where the usual ones don't work.
 * @param onStream receives those the other device opens, in a thread of its own.
 */
internal class DirectPeer(
    context: Context,
    private val portSearch: PortSearch? = null,
    private val onStream: (RoomStream) -> Unit = {},
) : Closeable {
    private val observer = ConnectionObserver()
    private val candidatesReady = CompletableFuture<Unit>()
    private val streams = CopyOnWriteArraySet<DirectStream>()
    private val isClosed = AtomicBoolean()
    private val connection = try {
        factory(context).createPeerConnection(configuration(), observer)
            ?: throw IOException("Direct connections aren't available")
    } catch (e: IOException) {
        portSearch?.close()
        throw e
    }

    /** The first message for the other device. */
    fun offer(): String {
        setLocal(await { observer -> whileOpen { createOffer(observer, MediaConstraints()) } })
        return localDescription()
    }

    /** @return what the device that made [offer] has to receive. */
    fun answer(offer: String): String {
        setRemote(SessionDescription(SessionDescription.Type.OFFER, offer))
        setLocal(await { observer -> whileOpen { createAnswer(observer, MediaConstraints()) } })
        return localDescription()
    }

    fun complete(answer: String) = setRemote(SessionDescription(SessionDescription.Type.ANSWER, answer))

    /** Has to be called once before [offer], for the connection to have a purpose. */
    fun newStream(): DirectStream = add(whileOpen { createDataChannel("room", DataChannel.Init()) })

    /** Using it once disposed crashes the app instead of throwing. */
    private fun <T> whileOpen(action: PeerConnection.() -> T): T = synchronized(connection) {
        if (isClosed.get()) throw IOException("The connection is closed")
        connection.action()
    }

    fun openStream(): RoomStream {
        val stream = newStream()
        try {
            stream.awaitOpen()
        } catch (e: IOException) {
            stream.close()
            throw e
        }
        return stream.toRoomStream()
    }

    private fun add(channel: DataChannel): DirectStream {
        val stream = DirectStream(channel) {
            streams -= it
            if (streams.isEmpty()) close()
        }
        streams += stream
        if (isClosed.get()) stream.close()
        return stream
    }

    /** With every way of reaching this device in it, so a message each way is enough. */
    private fun localDescription(): String {
        try {
            candidatesReady.get(GATHERING_SECONDS, TimeUnit.SECONDS)
        } catch (_: TimeoutException) {
            // What was found so far may be enough
        }
        return whileOpen { localDescription }?.description ?: throw IOException("There is no description")
    }

    private fun setLocal(description: SessionDescription) {
        await<Unit> { observer -> whileOpen { setLocalDescription(observer, description) } }
    }

    private fun setRemote(description: SessionDescription) {
        val reachable = portSearch?.candidate?.let {
            SessionDescription(description.type, "${description.description.trimEnd()}\r\na=$it\r\n")
        }
        await<Unit> { observer -> whileOpen { setRemoteDescription(observer, reachable ?: description) } }
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> await(request: (SdpObserver) -> Unit): T {
        val result = CompletableFuture<Any>()
        request(
            object : SdpObserver {
                override fun onCreateSuccess(description: SessionDescription) {
                    result.complete(description)
                }

                override fun onSetSuccess() {
                    result.complete(Unit)
                }

                override fun onCreateFailure(error: String?) {
                    result.completeExceptionally(IOException(error))
                }

                override fun onSetFailure(error: String?) {
                    result.completeExceptionally(IOException(error))
                }
            },
        )
        return try {
            result.get(REQUEST_SECONDS, TimeUnit.SECONDS) as T
        } catch (e: ExecutionException) {
            throw IOException("The description isn't valid", e)
        } catch (e: TimeoutException) {
            throw IOException("The description took too long", e)
        }
    }

    override fun close() {
        if (!isClosed.compareAndSet(false, true)) return
        // Its callbacks would wait for themselves.
        thread(name = "watch-party-direct-close", isDaemon = true) {
            streams.forEach(DirectStream::close)
            synchronized(connection) { connection.dispose() }
            portSearch?.close()
        }
    }

    private inner class ConnectionObserver : PeerConnection.Observer {
        override fun onIceGatheringChange(state: PeerConnection.IceGatheringState) {
            if (state == PeerConnection.IceGatheringState.COMPLETE) candidatesReady.complete(Unit)
        }

        override fun onConnectionChange(state: PeerConnection.PeerConnectionState) {
            logcat(LogPriority.DEBUG) { "The direct connection of the watch party is $state" }
            if (state == PeerConnection.PeerConnectionState.FAILED) close()
        }

        override fun onDataChannel(channel: DataChannel) {
            val stream = add(channel)
            thread(name = "watch-party-direct", isDaemon = true) {
                try {
                    stream.awaitOpen()
                    onStream(stream.toRoomStream())
                } catch (e: IOException) {
                    logcat(LogPriority.DEBUG, e) { "A stream of the watch party didn't open" }
                    stream.close()
                }
            }
        }

        override fun onSignalingChange(state: PeerConnection.SignalingState) = Unit
        override fun onIceConnectionChange(state: PeerConnection.IceConnectionState) = Unit
        override fun onIceConnectionReceivingChange(isReceiving: Boolean) = Unit
        override fun onIceCandidate(candidate: IceCandidate) = Unit
        override fun onIceCandidatesRemoved(candidates: Array<IceCandidate>) = Unit
        override fun onAddStream(stream: MediaStream) = Unit
        override fun onRemoveStream(stream: MediaStream) = Unit
        override fun onRenegotiationNeeded() = Unit
    }

    companion object {
        private const val GATHERING_SECONDS = 4L
        private const val REQUEST_SECONDS = 10L

        val ADDRESS_SERVERS = listOf(
            AddressServer("stun.cloudflare.com", 3478),
            AddressServer("stun.l.google.com", 19302),
        )

        @Volatile
        private var sharedFactory: PeerConnectionFactory? = null

        /** Loading it takes several megabytes of memory, so it waits until someone needs it. */
        private fun factory(context: Context): PeerConnectionFactory = sharedFactory ?: synchronized(this) {
            sharedFactory ?: create(context.applicationContext).also { sharedFactory = it }
        }

        private fun create(context: Context): PeerConnectionFactory = try {
            PeerConnectionFactory.initialize(
                PeerConnectionFactory.InitializationOptions.builder(context).createInitializationOptions(),
            )
            PeerConnectionFactory.builder().createPeerConnectionFactory()
        } catch (e: UnsatisfiedLinkError) {
            throw IOException("Direct connections don't work in this device", e)
        }

        private fun configuration() = PeerConnection.RTCConfiguration(
            listOf(PeerConnection.IceServer.builder(ADDRESS_SERVERS.map(AddressServer::url)).createIceServer()),
        ).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_ONCE
        }
    }
}
