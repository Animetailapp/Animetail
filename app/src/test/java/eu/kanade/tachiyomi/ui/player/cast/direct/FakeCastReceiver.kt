package eu.kanade.tachiyomi.ui.player.cast.direct

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import java.io.Closeable
import java.io.DataInputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.KeyStore
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket

/**
 * A cast receiver on localhost for tests: TLS with a self-signed certificate like a real one, the
 * Default Media Receiver's launch and status replies, and a record of when the sender hangs up.
 */
class FakeCastReceiver(private val mode: Mode = Mode.RECEIVER) : Closeable {

    enum class Mode {
        /** Answers like a receiver. */
        RECEIVER,

        /** Accepts the TCP connection and never starts TLS, like a device that is not a cast receiver. */
        SILENT,
    }

    private val server = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
    val port: Int get() = server.localPort

    private val accepted = CountDownLatch(1)
    private val senderClosed = CountDownLatch(1)

    @Volatile
    private var client: Socket? = null

    @Volatile
    private var output: OutputStream? = null
    private val writeLock = Any()

    /** Heartbeats received; a sender that leaks its connection keeps sending them. */
    val pings = AtomicInteger()

    /** The speeds asked for with SET_PLAYBACK_RATE, in order. */
    val speedChanges = CopyOnWriteArrayList<Double>()

    /** The LOAD requests received, in order. */
    val loads = CopyOnWriteArrayList<JsonObject>()

    /** Whether a load's speed is applied. Some TVs only report it. */
    @Volatile
    var appliesLoadedSpeed = true

    /** The content ids it can't play. */
    val refusedVideos = CopyOnWriteArraySet<String>()

    @Volatile
    var actualSpeed = 1.0
        private set

    @Volatile
    private var reportedSpeed: Double? = null

    @Volatile
    private var position = 0.0

    @Volatile
    private var positionAtNs = 0L

    init {
        Thread({ serve() }, "fake-cast-receiver").apply { isDaemon = true }.start()
    }

    private fun serve() {
        val plain = runCatching { server.accept() }.getOrNull() ?: return
        client = plain
        accepted.countDown()
        try {
            if (mode == Mode.SILENT) {
                // The sender's TLS hello arrives; read until the sender hangs up.
                while (plain.getInputStream().read() != -1) Unit
                return
            }
            val tls = tlsContext().socketFactory.createSocket(plain, null, plain.port, true) as SSLSocket
            tls.useClientMode = false
            tls.startHandshake()
            client = tls
            output = tls.getOutputStream()
            val input = DataInputStream(tls.getInputStream())
            while (true) handle(CastV2Message.readFrame(input))
        } catch (_: Exception) {
            // The sender hung up (or the test closed us).
        } finally {
            senderClosed.countDown()
        }
    }

    @Volatile
    private var appRunning = false

    private fun handle(message: CastV2Message) {
        val body = Json.parseToJsonElement(message.payloadUtf8 ?: return).jsonObject
        val requestId = body["requestId"]?.jsonPrimitive?.int ?: 0
        when (body["type"]?.jsonPrimitive?.content) {
            "PING" -> {
                pings.incrementAndGet()
                send(
                    message.destinationId,
                    message.sourceId,
                    message.namespace,
                    buildJsonObject {
                        put("type", "PONG")
                    },
                )
            }

            "LAUNCH" -> {
                appRunning = true
                send(RECEIVER_ID, message.sourceId, message.namespace, receiverStatus(requestId))
            }

            "GET_STATUS" -> if (message.namespace == CastV2Protocol.NS_RECEIVER) {
                send(RECEIVER_ID, message.sourceId, message.namespace, receiverStatus(requestId))
            } else {
                send(TRANSPORT_ID, message.sourceId, message.namespace, mediaStatus(requestId))
            }

            "LOAD" -> {
                loads += body
                val contentId = body["media"]?.jsonObject?.get("contentId")?.jsonPrimitive?.content
                if (contentId in refusedVideos) {
                    val refusal = buildJsonObject {
                        put("type", "LOAD_FAILED")
                        put("requestId", requestId)
                    }
                    return send(TRANSPORT_ID, message.sourceId, message.namespace, refusal)
                }
                val speed = body["playbackRate"]?.jsonPrimitive?.double ?: 1.0
                position = body["currentTime"]?.jsonPrimitive?.double ?: 0.0
                positionAtNs = System.nanoTime()
                reportedSpeed = speed
                actualSpeed = if (appliesLoadedSpeed) speed else 1.0
                send(TRANSPORT_ID, message.sourceId, message.namespace, mediaStatus(requestId))
            }

            // Like some TVs, which answer with what they were doing and tell the change right after.
            "PAUSE" -> {
                send(TRANSPORT_ID, message.sourceId, message.namespace, mediaStatus(requestId))
                send(TRANSPORT_ID, "*", message.namespace, mediaStatus(requestId = 0, playerState = "PAUSED"))
            }

            "SET_PLAYBACK_RATE" -> {
                val speed = body.getValue("playbackRate").jsonPrimitive.double
                advance()
                speedChanges += speed
                if (speed != reportedSpeed) actualSpeed = speed
                reportedSpeed = speed
                send(TRANSPORT_ID, message.sourceId, message.namespace, mediaStatus(requestId))
            }
        }
    }

    /** The receiver app stops on the TV side: its next status lists no app of ours. */
    fun stopAppOnTv() {
        appRunning = false
        send(RECEIVER_ID, "*", CastV2Protocol.NS_RECEIVER, receiverStatus(0))
    }

    /** A receiver status answering [requestId], as one delayed on the wire would arrive. */
    fun sendReceiverStatus(requestId: Int, appRunning: Boolean = this.appRunning, volume: Double = 0.5) {
        send(RECEIVER_ID, "*", CastV2Protocol.NS_RECEIVER, receiverStatus(requestId, appRunning, volume))
    }

    private fun receiverStatus(
        requestId: Int,
        appRunning: Boolean = this.appRunning,
        volume: Double = 0.5,
    ) = buildJsonObject {
        put("type", "RECEIVER_STATUS")
        put("requestId", requestId)
        putJsonObject("status") {
            put(
                "applications",
                buildJsonArray {
                    if (appRunning) {
                        add(
                            buildJsonObject {
                                put("appId", CastV2Protocol.DEFAULT_MEDIA_RECEIVER_APP_ID)
                                put("sessionId", SESSION_ID)
                                put("transportId", TRANSPORT_ID)
                            },
                        )
                    }
                },
            )
            putJsonObject("volume") { put("level", volume) }
        }
    }

    private fun advance() {
        val now = System.nanoTime()
        position += (now - positionAtNs) / 1e9 * actualSpeed
        positionAtNs = now
    }

    private fun mediaStatus(requestId: Int, playerState: String = "PLAYING") = buildJsonObject {
        put("type", "MEDIA_STATUS")
        put("requestId", requestId)
        put(
            "status",
            buildJsonArray {
                val speed = reportedSpeed ?: return@buildJsonArray
                advance()
                add(
                    buildJsonObject {
                        put("mediaSessionId", 1)
                        put("playerState", playerState)
                        put("currentTime", position)
                        put("playbackRate", speed)
                    },
                )
            },
        )
    }

    private fun send(source: String, destination: String, namespace: String, payload: JsonObject) {
        val out = output ?: return
        synchronized(writeLock) {
            CastV2Message.writeFrame(
                out,
                CastV2Message(
                    sourceId = source,
                    destinationId = destination,
                    namespace = namespace,
                    payloadUtf8 = payload.toString(),
                ),
            )
        }
    }

    fun awaitConnection(seconds: Long = 5): Boolean = accepted.await(seconds, TimeUnit.SECONDS)

    /** True once the sender closed its socket. */
    fun awaitSenderClosed(seconds: Long): Boolean = senderClosed.await(seconds, TimeUnit.SECONDS)

    /** Drops the connection from the receiver side. */
    fun hangUp() {
        runCatching { client?.close() }
    }

    override fun close() {
        hangUp()
        runCatching { server.close() }
    }

    companion object {
        const val SESSION_ID = "fake-session"
        const val TRANSPORT_ID = "fake-transport"
        private const val RECEIVER_ID = CastV2Protocol.RECEIVER_ID

        private fun tlsContext(): SSLContext {
            val keyStore = KeyStore.getInstance("PKCS12").apply {
                FakeCastReceiver::class.java.getResourceAsStream("/cast/fake-receiver.p12")!!.use {
                    load(it, "changeit".toCharArray())
                }
            }
            val keyManagers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply {
                init(keyStore, "changeit".toCharArray())
            }.keyManagers
            return SSLContext.getInstance("TLS").apply { init(keyManagers, null, null) }
        }
    }
}
