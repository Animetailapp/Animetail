package com.animetail.desktop.connections

import com.animetail.desktop.i18n.LocaleManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.Closeable
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.net.StandardProtocolFamily
import java.net.UnixDomainSocketAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.SocketChannel
import java.util.UUID

data class DiscordRpcConfig(
    val enabled: Boolean,
    val useChapterTitle: Boolean,
    val showProgress: Boolean,
    val showTimestamps: Boolean,
    val customMessage: String,
    val incognito: Boolean,
    val activityType: Int = 3,
    val buttonLabel: String = "",
    val buttonUrl: String = "",
    val rpcStatus: Int = 1,
    val showButtons: Boolean = true,
    val showDownloadButton: Boolean = true,
    val showDiscordButton: Boolean = true,
)

class DiscordRpcService(
    private val scope: CoroutineScope,
    private val configProvider: () -> DiscordRpcConfig,
    private val appId: String = "1173423931865170070",
) {
    private val mutex = Mutex()
    private val isWindows: Boolean = System.getProperty("os.name").orEmpty().lowercase().contains("win")
    private val pid: Long = runCatching { ProcessHandle.current().pid() }.getOrDefault(0L)

    @Volatile
    private var transport: IpcTransport? = null

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    fun updateBrowsing(screenName: String) {
        scope.launch(Dispatchers.IO) {
            val config = configProvider()
            if (!shouldPublish(config)) {
                clearInternal()
                return@launch
            }
            val details = sanitizeRequired(
                config.customMessage.ifBlank {
                    LocaleManager.trOrDefault("desktop_discord_browsing", "Browsing Animetail")
                },
            )
            val state = sanitizeOptional(screenName)
            val activity = JSONObject()
                .put("type", resolveActivityType(config.activityType))
                .put("details", details)
                .apply {
                    if (state != null) put("state", state)
                    put(
                        "assets",
                        JSONObject()
                            .put("large_image", DEFAULT_IMAGE_KEY)
                            .put("large_text", "Animetail"),
                    )
                    applyOptionalButtons(config)
                }
            sendActivityInternal(activity)
        }
    }

    fun updateWatching(
        title: String,
        episodeName: String,
        coverUrl: String? = null,
        startEpochSec: Long? = null,
        endEpochSec: Long? = null,
    ) {
        scope.launch(Dispatchers.IO) {
            val config = configProvider()
            if (!shouldPublish(config)) {
                clearInternal()
                return@launch
            }
            val details = sanitizeRequired(title)
            val state = when {
                config.customMessage.isNotBlank() -> sanitizeOptional(config.customMessage)
                config.showProgress -> sanitizeOptional(episodeName)
                else -> null
            }
            val activity = JSONObject()
                .put("type", resolveActivityType(config.activityType))
                .put("details", details)
                .apply {
                    if (state != null) put("state", state)
                    if (config.showTimestamps && startEpochSec != null && startEpochSec > 0L) {
                        val timestamps = JSONObject().put("start", startEpochSec)
                        if (endEpochSec != null && endEpochSec >= startEpochSec) {
                            timestamps.put("end", endEpochSec)
                        }
                        put("timestamps", timestamps)
                    }
                    put(
                        "assets",
                        JSONObject()
                            .put("large_image", resolveLargeImage(coverUrl))
                            .put("large_text", details),
                    )
                    applyOptionalButtons(config)
                }
            sendActivityInternal(activity)
        }
    }

    fun updateReading(
        title: String,
        chapterName: String,
        pageInfo: String? = null,
        coverUrl: String? = null,
    ) {
        scope.launch(Dispatchers.IO) {
            val config = configProvider()
            if (!shouldPublish(config)) {
                clearInternal()
                return@launch
            }
            val details = sanitizeRequired(title)
            val state = when {
                config.customMessage.isNotBlank() -> sanitizeOptional(config.customMessage)

                config.useChapterTitle && config.showProgress && !pageInfo.isNullOrBlank() ->
                    sanitizeOptional("$chapterName • $pageInfo")

                config.useChapterTitle -> sanitizeOptional(chapterName)

                config.showProgress && !pageInfo.isNullOrBlank() -> sanitizeOptional(pageInfo)

                else -> null
            }
            val activity = JSONObject()
                .put("type", resolveActivityType(config.activityType))
                .put("details", details)
                .apply {
                    if (state != null) put("state", state)
                    if (config.showTimestamps) {
                        put("timestamps", JSONObject().put("start", System.currentTimeMillis() / 1000L))
                    }
                    put(
                        "assets",
                        JSONObject()
                            .put("large_image", resolveLargeImage(coverUrl))
                            .put("large_text", details),
                    )
                    applyOptionalButtons(config)
                }
            sendActivityInternal(activity)
        }
    }

    fun clear() {
        scope.launch(Dispatchers.IO) {
            clearInternal()
        }
    }

    fun disconnect() {
        scope.launch(Dispatchers.IO) {
            mutex.withLock {
                closeTransportLocked(sendCloseFrame = true)
            }
        }
    }

    private fun shouldPublish(config: DiscordRpcConfig): Boolean = config.enabled && !config.incognito

    private suspend fun sendActivityInternal(activity: JSONObject?) {
        mutex.withLock {
            runCatching {
                val conn = ensureConnectedLocked() ?: return@withLock
                val args = JSONObject().put("pid", pid)
                if (activity != null) {
                    args.put("activity", activity)
                } else {
                    args.put("activity", JSONObject.NULL)
                }
                val payload = JSONObject()
                    .put("cmd", "SET_ACTIVITY")
                    .put("args", args)
                    .put("nonce", UUID.randomUUID().toString())
                writeFrame(conn, OP_FRAME, payload.toString())
                readResponseFrame(conn)
            }.onFailure {
                closeTransportLocked(sendCloseFrame = false)
            }
        }
    }

    private suspend fun clearInternal() {
        mutex.withLock {
            val conn = transport ?: return@withLock
            runCatching {
                val args = JSONObject()
                    .put("pid", pid)
                    .put("activity", JSONObject.NULL)
                val payload = JSONObject()
                    .put("cmd", "SET_ACTIVITY")
                    .put("args", args)
                    .put("nonce", UUID.randomUUID().toString())
                writeFrame(conn, OP_FRAME, payload.toString())
                readResponseFrame(conn)
            }.onFailure {
                closeTransportLocked(sendCloseFrame = false)
            }
        }
    }

    private fun ensureConnectedLocked(): IpcTransport? {
        transport?.let { return it }

        val opened = openAvailableTransport() ?: run {
            _isConnected.value = false
            return null
        }

        return try {
            val handshake = JSONObject()
                .put("v", 1)
                .put("client_id", appId)
                .toString()
            writeFrame(opened, OP_HANDSHAKE, handshake)
            val responseJson = readResponseFrame(opened)
            val event = responseJson?.optString("evt").orEmpty()
            if (event.equals("ERROR", ignoreCase = true)) {
                runCatching { opened.close() }
                _isConnected.value = false
                null
            } else {
                transport = opened
                _isConnected.value = true
                opened
            }
        } catch (_: Exception) {
            runCatching { opened.close() }
            _isConnected.value = false
            null
        }
    }

    private fun closeTransportLocked(sendCloseFrame: Boolean) {
        val current = transport
        transport = null
        _isConnected.value = false
        if (current != null) {
            if (sendCloseFrame) {
                runCatching { writeFrame(current, OP_CLOSE, "{}") }
            }
            runCatching { current.close() }
        }
    }

    private fun openAvailableTransport(): IpcTransport? {
        return if (isWindows) {
            openWindowsPipe()
        } else {
            openUnixSocket()
        }
    }

    private fun openWindowsPipe(): IpcTransport? {
        for (i in 0..9) {
            val path = "\\\\.\\pipe\\discord-ipc-$i"
            val opened = runCatching { WindowsPipeTransport(RandomAccessFile(path, "rw")) }.getOrNull()
            if (opened != null) return opened
        }
        return null
    }

    private fun openUnixSocket(): IpcTransport? {
        val dirs = listOfNotNull(
            System.getenv("XDG_RUNTIME_DIR")?.takeIf { it.isNotBlank() },
            System.getenv("TMPDIR")?.takeIf { it.isNotBlank() },
            "/tmp",
        ).distinct()

        for (dir in dirs) {
            val cleanDir = dir.trimEnd('/')
            for (i in 0..9) {
                val socketPath = "$cleanDir/discord-ipc-$i"
                if (!File(socketPath).exists()) continue
                val opened = runCatching {
                    val address = UnixDomainSocketAddress.of(socketPath)
                    val channel = SocketChannel.open(StandardProtocolFamily.UNIX)
                    channel.connect(address)
                    UnixSocketTransport(channel)
                }.getOrNull()
                if (opened != null) return opened
            }
        }
        return null
    }

    private fun writeFrame(conn: IpcTransport, opcode: Int, jsonPayload: String) {
        val payloadBytes = jsonPayload.toByteArray(Charsets.UTF_8)
        val frame = ByteBuffer.allocate(HEADER_SIZE + payloadBytes.size)
            .order(ByteOrder.LITTLE_ENDIAN)
            .putInt(opcode)
            .putInt(payloadBytes.size)
            .put(payloadBytes)
            .array()
        conn.write(frame)
    }

    private fun readResponseFrame(conn: IpcTransport): JSONObject? {
        repeat(MAX_READ_ATTEMPTS) {
            val headerBytes = ByteArray(HEADER_SIZE)
            conn.readFully(headerBytes)
            val header = ByteBuffer.wrap(headerBytes).order(ByteOrder.LITTLE_ENDIAN)
            val opcode = header.int
            val length = header.int
            if (length < 0 || length > MAX_FRAME_BYTES) {
                throw IOException("Invalid Discord IPC frame length: $length")
            }
            val bodyBytes = ByteArray(length)
            if (length > 0) {
                conn.readFully(bodyBytes)
            }
            val body = bodyBytes.toString(Charsets.UTF_8)
            when (opcode) {
                OP_PING -> {
                    writeFrame(conn, OP_PONG, body)
                }

                OP_CLOSE -> {
                    throw EOFException("Discord IPC closed by peer")
                }

                OP_FRAME, OP_HANDSHAKE -> {
                    return runCatching { JSONObject(body) }.getOrNull()
                }

                else -> {
                    // Ignore unknown/pong frames and keep reading for the command reply.
                }
            }
        }
        return null
    }

    private fun resolveActivityType(configured: Int): Int = when (configured) {
        ACTIVITY_PLAYING, ACTIVITY_LISTENING, ACTIVITY_WATCHING, ACTIVITY_COMPETING -> configured
        else -> ACTIVITY_WATCHING
    }

    private fun JSONObject.applyOptionalButtons(config: DiscordRpcConfig) {
        if (!config.showButtons) return
        val buttons = JSONArray()
        val label = config.buttonLabel.replace(CONTROL_CHARS_REGEX, " ").trim().take(32)
        val url = config.buttonUrl.trim()
        val validUrl = url.startsWith("http://", ignoreCase = true) ||
            url.startsWith("https://", ignoreCase = true)
        if (label.isNotEmpty() && validUrl) {
            buttons.put(JSONObject().put("label", label).put("url", url))
        } else {
            if (config.showDownloadButton) {
                buttons.put(
                    JSONObject()
                        .put("label", "Download Animetail")
                        .put("url", "https://github.com/Animetailapp/Animetail/releases"),
                )
            }
            if (config.showDiscordButton) {
                buttons.put(
                    JSONObject()
                        .put("label", "Join Discord")
                        .put("url", "https://discord.gg/fvskrQZb9j"),
                )
            }
        }
        if (buttons.length() > 0) {
            put("buttons", buttons)
        }
    }

    private fun resolveLargeImage(coverUrl: String?): String {
        val trimmed = coverUrl?.trim().orEmpty()
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            DEFAULT_IMAGE_KEY
        }
    }

    private fun sanitizeOptional(value: String?): String? {
        val cleaned = value
            ?.replace(CONTROL_CHARS_REGEX, " ")
            ?.trim()
            .orEmpty()
        if (cleaned.isEmpty()) return null
        return enforceLength(cleaned)
    }

    private fun sanitizeRequired(value: String): String {
        val cleaned = value
            .replace(CONTROL_CHARS_REGEX, " ")
            .trim()
            .ifEmpty { "Animetail" }
        return enforceLength(cleaned)
    }

    private fun enforceLength(text: String): String = when {
        text.length < MIN_TEXT_LENGTH -> text.padEnd(MIN_TEXT_LENGTH, ' ')
        text.length > MAX_TEXT_LENGTH -> text.take(MAX_TEXT_LENGTH - 3) + "..."
        else -> text
    }

    private interface IpcTransport : Closeable {
        fun write(bytes: ByteArray)
        fun readFully(buffer: ByteArray)
    }

    private class WindowsPipeTransport(
        private val file: RandomAccessFile,
    ) : IpcTransport {
        override fun write(bytes: ByteArray) {
            file.write(bytes)
        }

        override fun readFully(buffer: ByteArray) {
            file.readFully(buffer)
        }

        override fun close() {
            file.close()
        }
    }

    private class UnixSocketTransport(
        private val channel: SocketChannel,
    ) : IpcTransport {
        override fun write(bytes: ByteArray) {
            val buf = ByteBuffer.wrap(bytes)
            while (buf.hasRemaining()) {
                channel.write(buf)
            }
        }

        override fun readFully(buffer: ByteArray) {
            val buf = ByteBuffer.wrap(buffer)
            while (buf.hasRemaining()) {
                val read = channel.read(buf)
                if (read < 0) {
                    throw EOFException("Unexpected EOF on Discord IPC unix socket")
                }
            }
        }

        override fun close() {
            channel.close()
        }
    }

    companion object {
        private const val OP_HANDSHAKE = 0
        private const val OP_FRAME = 1
        private const val OP_CLOSE = 2
        private const val OP_PING = 3
        private const val OP_PONG = 4

        private const val HEADER_SIZE = 8
        private const val MAX_FRAME_BYTES = 1024 * 1024
        private const val MAX_READ_ATTEMPTS = 8

        private const val ACTIVITY_PLAYING = 0
        private const val ACTIVITY_LISTENING = 2
        private const val ACTIVITY_WATCHING = 3
        private const val ACTIVITY_COMPETING = 5

        private const val MIN_TEXT_LENGTH = 2
        private const val MAX_TEXT_LENGTH = 128

        private const val DEFAULT_IMAGE_KEY = "animetail_logo"
        private val CONTROL_CHARS_REGEX = Regex("[\\p{Cntrl}]+")
    }
}
