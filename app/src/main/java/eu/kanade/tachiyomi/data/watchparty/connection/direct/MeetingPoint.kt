package eu.kanade.tachiyomi.data.watchparty.connection.direct

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonArray
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import logcat.LogPriority
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString
import tachiyomi.core.common.util.system.logcat
import java.io.Closeable
import java.io.IOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * Where two devices that only know the same [secret] leave each other a few messages, to then connect directly.
 *
 * It uses several public Nostr servers at once, which take messages from anyone without an account and don't keep these
 * ones. They see the address of the device and encrypted bytes under a name that means nothing, never the secret.
 *
 * @param inbox which of the messages left with the same secret are for this device.
 * @param onMessage is called once for each, from the thread of one of the connections.
 * @param onReachable tells whether any server is connected right now.
 * @param isOnlyLive leaves out what was sent before connecting. Some servers keep it for a few minutes anyway.
 */
internal class MeetingPoint(
    private val secret: String,
    inbox: String,
    private val onMessage: (ByteArray) -> Unit,
    private val onReachable: (Boolean) -> Unit = {},
    private val isOnlyLive: Boolean = false,
) : Closeable {
    private val envelope = Envelope(secret)
    private val inboxTopic = topic(inbox)
    private val signer by lazy { DisposableKey() }
    private val servers = SERVERS.map(::Server)
    private val retries = Executors.newSingleThreadScheduledExecutor {
        Thread(it, "watch-party-meeting").apply {
            isDaemon =
                true
        }
    }
    private val outbox = mutableListOf<Outgoing>()
    private val reachable = CompletableFuture<Unit>()
    private var turn = 0
    private val seen = object : LinkedHashMap<ByteString, Unit>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<ByteString, Unit>) = size > MAX_SEEN
    }

    @Volatile
    private var isClosed = false

    private class Outgoing(val topic: String, val content: String, val atMillis: Long)

    fun open() {
        servers.forEach(Server::connect)
        retries.scheduleWithFixedDelay(::repeat, REPEAT_SECONDS, REPEAT_SECONDS, TimeUnit.SECONDS)
    }

    /**
     * Leaves [message] in the servers that are connected, and in the others if they connect soon. It's repeated for a
     * while, as they don't say when nobody was there to receive it.
     */
    fun leave(inbox: String, message: ByteArray) {
        val outgoing = Outgoing(topic(inbox), encrypt(message), System.currentTimeMillis())
        synchronized(outbox) { outbox += outgoing }
        send(outgoing)
    }

    /**
     * Leaves [message] once, in a few of the servers or [everywhere]. Each server limits how much a device can leave.
     */
    fun pass(inbox: String, message: ByteArray, everywhere: Boolean) {
        val event = event(topic(inbox), encrypt(message))
        val ready = servers.filter { it.isReady }
        val chosen = if (everywhere) {
            ready
        } else {
            List(minOf(SERVERS_PER_PASS, ready.size)) {
                ready[
                    (turn + it) %
                        ready.size,
                ]
            }
        }
        turn++
        chosen.forEach { it.send(event) }
    }

    /** @throws IOException when none of the servers can be used. */
    fun awaitReachable() {
        try {
            reachable.get(REACHABLE_SECONDS, TimeUnit.SECONDS)
        } catch (e: TimeoutException) {
            throw IOException("The public servers can't be used", e)
        }
    }

    private fun repeat() = pending().forEach(::send)

    /** The servers ignore a message they already passed on, so each time it goes in a new event. */
    private fun send(outgoing: Outgoing) {
        val event = event(outgoing.topic, outgoing.content)
        servers.forEach { it.send(event) }
    }

    private fun pending() = synchronized(outbox) {
        val oldest = System.currentTimeMillis() - OUTBOX_MILLIS
        outbox.removeAll { it.atMillis < oldest }
        outbox.toList()
    }

    private fun topic(inbox: String) = "animetail party $inbox $secret".encodeUtf8().sha256().hex()

    private fun encrypt(message: ByteArray): String = envelope.seal(message).toByteString().base64()

    private fun decrypt(content: String): ByteArray? = content.decodeBase64()?.toByteArray()?.let(envelope::open)

    /** What the Nostr protocol calls an ephemeral event, which servers pass on and forget. */
    private fun event(topic: String, content: String): String {
        val publicKey = signer.publicKey.toByteString().hex()
        val seconds = System.currentTimeMillis() / 1_000
        val tags = buildJsonArray {
            addJsonArray {
                add(TOPIC_TAG)
                add(topic)
            }
        }
        val signed = buildJsonArray {
            add(0)
            add(publicKey)
            add(seconds)
            add(KIND)
            add(tags)
            add(content)
        }
        val id = signed.toString().encodeUtf8().sha256()
        val event = buildJsonObject {
            put("id", id.hex())
            put("pubkey", publicKey)
            put("created_at", seconds)
            put("kind", KIND)
            put("tags", tags)
            put("content", content)
            put("sig", signer.sign(id.toByteArray()).toByteString().hex())
        }
        return JsonArray(listOf(JsonPrimitive("EVENT"), event)).toString()
    }

    private fun onEvent(event: Map<String, kotlinx.serialization.json.JsonElement>) {
        val content = event["content"]?.jsonPrimitive?.contentOrNull ?: return
        if (synchronized(seen) { seen.put(content.encodeUtf8().sha256(), Unit) } != null) return
        decrypt(content)?.let(onMessage)
    }

    private fun onServerChanged() = onReachable(servers.any { it.isReady })

    private inner class Server(private val address: String) : WebSocketListener() {
        @Volatile
        var isReady = false
            private set

        @Volatile
        private var socket: WebSocket? = null
        private var failures = 0

        @Synchronized
        fun connect() {
            if (!isClosed) socket = client.newWebSocket(Request.Builder().url(address).build(), this)
        }

        fun send(event: String) {
            if (isReady) socket?.send(event)
        }

        override fun onOpen(webSocket: WebSocket, response: Response) {
            val request = buildJsonArray {
                add("REQ")
                add(SUBSCRIPTION)
                add(
                    buildJsonObject {
                        putJsonArray("kinds") { add(KIND) }
                        putJsonArray("#$TOPIC_TAG") { add(inboxTopic) }
                    },
                )
            }
            webSocket.send(request.toString())
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            if (text.length > MAX_MESSAGE_LENGTH) return
            try {
                val message = Json.parseToJsonElement(text) as? JsonArray ?: return
                when (message.firstOrNull()?.jsonPrimitive?.contentOrNull) {
                    "EOSE" -> onSubscribed()
                    "EVENT" -> if (isReady || !isOnlyLive) message.getOrNull(2)?.jsonObject?.let(::onEvent)
                    "CLOSED" -> webSocket.cancel()
                }
            } catch (e: SerializationException) {
                logcat(LogPriority.DEBUG, e) { "Unexpected message from $address" }
            } catch (e: IllegalArgumentException) {
                logcat(LogPriority.DEBUG, e) { "Unexpected message from $address" }
            }
        }

        private fun onSubscribed() {
            failures = 0
            isReady = true
            reachable.complete(Unit)
            onServerChanged()
            logcat(LogPriority.DEBUG) { "Meeting at $address" }
            pending().forEach { send(event(it.topic, it.content)) }
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(NORMAL, null)
            retry(webSocket)
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            logcat(LogPriority.DEBUG) { "$address failed: $t" }
            retry(webSocket)
        }

        /** Closing may be told and fail afterwards, and only the first one counts. */
        private fun retry(lost: WebSocket) {
            synchronized(this) {
                if (lost !== socket) return
                socket = null
            }
            isReady = false
            if (isClosed) return
            onServerChanged()
            val seconds = RETRY_SECONDS[minOf(failures++, RETRY_SECONDS.lastIndex)]
            runCatching { retries.schedule(::connect, seconds, TimeUnit.SECONDS) }
        }

        @Synchronized
        fun close() {
            socket?.let { if (!it.close(NORMAL, null)) it.cancel() }
        }
    }

    override fun close() {
        isClosed = true
        retries.shutdownNow()
        servers.forEach(Server::close)
    }

    private companion object {
        /** Any of them is enough. Checked in December 2026 to pass on this kind of messages. */
        val SERVERS = listOf(
            "https://nos.lol",
            "https://relay.primal.net",
            "https://nostr.mom",
            "https://relay.snort.social",
            "https://offchain.pub",
        )
        const val KIND = 24_817
        const val TOPIC_TAG = "x"
        const val SUBSCRIPTION = "party"
        const val MAX_SEEN = 500
        const val MAX_MESSAGE_LENGTH = 64 * 1024
        const val OUTBOX_MILLIS = 20_000L
        const val REPEAT_SECONDS = 4L
        const val CONNECT_TIMEOUT_SECONDS = 5L
        const val REACHABLE_SECONDS = 8L
        const val SERVERS_PER_PASS = 2
        const val NORMAL = 1000
        val RETRY_SECONDS = longArrayOf(2, 5, 15, 60, 300)

        // Without the cookies or the name of the app that its other connections carry.
        val client by lazy {
            OkHttpClient.Builder()
                .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .pingInterval(30, TimeUnit.SECONDS)
                .build()
        }
    }
}
