package eu.kanade.tachiyomi.data.watchparty.connection.syncplay

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import java.io.BufferedReader
import java.io.Closeable
import java.io.IOException
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import javax.net.ssl.SSLParameters
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

data class SyncplayAddress(val host: String, val port: Int) {
    override fun toString() = "$host:$port"
}

/** @param isHost only known of the ones that use this app. */
data class SyncplayUser(
    val name: String,
    val isHost: Boolean = false,
    val title: String? = null,
    val durationSeconds: Double? = null,
)

/** Where a video is. It's of the moment it's received, so the delay of the network is already in it. */
data class SyncplayPlayback(val positionSeconds: Double, val isPaused: Boolean)

/** What a room of Syncplay tells, always from the thread that runs [SyncplayClient.run]. */
interface SyncplayListener {
    /** Where this device is, which the server asks for every second. Null until it's known, not to hold back the others. */
    fun playback(): SyncplayPlayback?

    /** @param isChange somebody moved, paused or resumed it, instead of only telling where it is. */
    fun onPlayback(playback: SyncplayPlayback, isChange: Boolean)

    fun onChat(userName: String, text: String)

    /** @param users everyone in the room but this device. */
    fun onUsers(users: List<SyncplayUser>)
}

/**
 * A user of a Syncplay room, which people can also join from a computer.
 *
 * Whoever runs the server can read what goes through it: unlike the other servers, it needs to understand the messages.
 *
 * @param isHost is told to the others, for this app to know whom to follow.
 */
class SyncplayClient private constructor(
    private val socket: Socket,
    private val reader: BufferedReader,
    private val roomName: String,
    userName: String,
    private val isHost: Boolean,
    private val listener: SyncplayListener,
) : Closeable by socket {
    /** The server changes it when somebody else in the room has the same one. */
    @Volatile
    var userName = userName.take(MAX_USER_NAME_LENGTH)
        private set
    private val others = sortedMapOf<String, SyncplayUser>()
    private var roundTripSeconds = 0.0

    /** Until the server repeats this number, what it sends is from before the last own change. */
    private var ownChange = 0
    private val lock = Any()

    /** Blocks until the connection ends. */
    fun run(onEntered: () -> Unit) {
        send("Hello") {
            put("username", userName)
            putJsonObject("room") { put("name", roomName) }
            put("version", PROTOCOL)
            put("realversion", VERSION)
            putJsonObject("features") {
                put("sharedPlaylists", false)
                put("chat", true)
                put("featureList", true)
                put("readiness", false)
                put("managedRooms", false)
                put(HOST_FEATURE, isHost)
            }
        }
        while (true) {
            val line = reader.readLine() ?: throw IOException("The server closed the connection")
            val message = try {
                Json.parseToJsonElement(line) as? JsonObject ?: continue
            } catch (_: SerializationException) {
                continue
            }
            message.forEach { (kind, content) -> if (content is JsonObject) onMessage(kind, content, onEntered) }
        }
    }

    private fun onMessage(kind: String, content: JsonObject, onEntered: () -> Unit) {
        when (kind) {
            "Hello" -> {
                userName = content.text("username") ?: userName
                onEntered()
                socket.getOutputStream().writeLine("""{"List": null}""")
            }

            "State" -> onState(content)

            "Chat" -> onChat(content)

            "List" -> onList(content)

            "Set" -> (content["user"] as? JsonObject)?.let(::onUserChanges)

            "Error" -> throw IOException("The server refused: ${content.text("message")}")
        }
    }

    private fun onState(state: JsonObject) {
        val ping = state["ping"] as? JsonObject
        ping?.number("clientLatencyCalculation")?.let {
            roundTripSeconds = (now() - it).coerceIn(0.0, MAX_DELAY_SECONDS)
        }
        val pending = state["ignoringOnTheFly"] as? JsonObject
        val serverChange = pending?.integer("server")
        val isOutdated = synchronized(lock) {
            if (pending?.integer("client") == ownChange) ownChange = 0
            ownChange != 0
        }
        val received = state["playstate"] as? JsonObject
        val setBy = received?.text("setBy")
        if (received != null && !isOutdated && setBy != null && setBy != userName) {
            val isPaused = received.flag("paused") ?: true
            val delay = if (isPaused) 0.0 else roundTripSeconds / 2
            val playback = SyncplayPlayback((received.number("position") ?: 0.0) + delay, isPaused)
            listener.onPlayback(playback, isChange = serverChange != null)
        }
        sendState(listener.playback(), ping?.number("latencyCalculation"), serverChange)
    }

    private fun onChat(chat: JsonObject) {
        val author = chat.text("username") ?: return
        if (author != userName) listener.onChat(author, chat.text("message") ?: return)
    }

    private fun onList(rooms: JsonObject) {
        others.clear()
        (rooms[roomName] as? JsonObject)?.forEach { (name, user) -> if (user is JsonObject) update(name, user) }
        listener.onUsers(others.values.toList())
    }

    private fun onUserChanges(users: JsonObject) {
        users.forEach { (name, change) ->
            if (change !is JsonObject) return@forEach
            val isInRoom = (change["room"] as? JsonObject)?.text("name") == roomName
            val event = change["event"] as? JsonObject
            if (isInRoom &&
                event?.containsKey("left") != true
            ) {
                update(name, change, event ?: change)
            } else {
                others -= name
            }
        }
        listener.onUsers(others.values.toList())
    }

    private fun update(name: String, user: JsonObject, details: JsonObject = user) {
        if (name == userName) return
        val known = others[name] ?: SyncplayUser(name)
        val file = user["file"] as? JsonObject
        others[name] = known.copy(
            isHost = (details["features"] as? JsonObject)?.flag(HOST_FEATURE) ?: known.isHost,
            title = file?.text("name") ?: known.title,
            durationSeconds = file?.number("duration") ?: known.durationSeconds,
        )
    }

    /** Tells the others that this device moved, paused or resumed the video. */
    fun change(playback: SyncplayPlayback, isSeek: Boolean) {
        val number = synchronized(lock) { ++ownChange }
        sendState(playback, answeredPing = null, serverChange = null, number, isSeek)
    }

    /** The servers cut long messages, so they go in several. */
    fun chat(text: String) = text.chunked(MAX_CHAT_LENGTH).forEach { part ->
        socket.getOutputStream().writeLine(buildJsonObject { put("Chat", part) }.toString())
    }

    /** Tells the others what this device plays. */
    fun open(title: String, durationSeconds: Double) = send("Set") {
        putJsonObject("file") {
            put("name", title.take(MAX_TITLE_LENGTH))
            put("duration", durationSeconds)
            put("size", 0)
        }
    }

    private fun sendState(
        playback: SyncplayPlayback?,
        answeredPing: Double?,
        serverChange: Int?,
        change: Int? = null,
        isSeek: Boolean = false,
    ) = send("State") {
        if (playback != null) {
            putJsonObject("playstate") {
                put("position", playback.positionSeconds)
                put("paused", playback.isPaused)
                put("doSeek", isSeek)
            }
        }
        putJsonObject("ping") {
            answeredPing?.let { put("latencyCalculation", it) }
            put("clientLatencyCalculation", now())
            put("clientRtt", roundTripSeconds)
        }
        if (serverChange != null || change != null) {
            putJsonObject("ignoringOnTheFly") {
                serverChange?.let { put("server", it) }
                change?.let { put("client", it) }
            }
        }
    }

    private fun send(kind: String, content: JsonObjectBuilder.() -> Unit) =
        socket.getOutputStream().writeLine(buildJsonObject { putJsonObject(kind, content) }.toString())

    companion object {
        private const val HOST_FEATURE = "animetailHost"
        private const val PROTOCOL = "1.2.255"
        private const val VERSION = "1.7.5"
        private const val CONNECT_TIMEOUT_MILLIS = 8_000

        /** The server sends something every second. */
        private const val SILENCE_TIMEOUT_MILLIS = 20_000
        private const val MAX_USER_NAME_LENGTH = 16
        private const val MAX_ROOM_NAME_LENGTH = 35
        private const val MAX_CHAT_LENGTH = 150
        private const val MAX_TITLE_LENGTH = 250
        private const val MAX_DELAY_SECONDS = 5.0

        /** @throws IOException when the server can't be reached. */
        fun connect(
            address: SyncplayAddress,
            roomName: String,
            userName: String,
            isHost: Boolean,
            listener: SyncplayListener,
        ): SyncplayClient {
            val socket = connect(address)
            return SyncplayClient(
                socket,
                socket.getInputStream().bufferedReader(),
                roomName.take(MAX_ROOM_NAME_LENGTH),
                userName,
                isHost,
                listener,
            )
        }

        /** @throws IOException when the server can't be reached. */
        fun connect(address: SyncplayAddress): Socket {
            val socket = Socket()
            try {
                socket.connect(InetSocketAddress(address.host, address.port), CONNECT_TIMEOUT_MILLIS)
                socket.soTimeout = SILENCE_TIMEOUT_MILLIS
                socket.tcpNoDelay = true
                socket.getOutputStream().writeLine("""{"TLS": {"startTLS": "send"}}""")
                // Read byte by byte, as what comes after this line may already be encrypted.
                val answer = generateSequence { socket.getInputStream().read().takeIf { it != -1 && it != '\n'.code } }
                    .take(MAX_ANSWER_LENGTH).map(Int::toChar).joinToString("")
                return if ("\"true\"" in answer) socket.encrypted(address) else socket
            } catch (e: IOException) {
                socket.close()
                throw e
            }
        }

        private const val MAX_ANSWER_LENGTH = 1_000

        private fun Socket.encrypted(address: SyncplayAddress): Socket {
            val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
            val encrypted = factory.createSocket(this, address.host, address.port, true) as SSLSocket
            encrypted.sslParameters = SSLParameters().apply { endpointIdentificationAlgorithm = "HTTPS" }
            encrypted.startHandshake()
            return encrypted
        }

        private fun now() = System.currentTimeMillis() / 1_000.0
    }
}

private fun OutputStream.writeLine(line: String) = synchronized(this) {
    write("$line\r\n".toByteArray())
    flush()
}

private fun JsonObject.primitive(name: String) = this[name] as? JsonPrimitive

private fun JsonObject.text(name: String) = primitive(name)?.contentOrNull

private fun JsonObject.number(name: String) = primitive(name)?.doubleOrNull

private fun JsonObject.integer(name: String) = primitive(name)?.intOrNull

private fun JsonObject.flag(name: String) = primitive(name)?.booleanOrNull
