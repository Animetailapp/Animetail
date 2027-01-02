package com.animetail.desktop.player

import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaContentFeatures
import fi.iki.elonen.NanoHTTPD
import logcat.LogPriority
import logcat.LogcatBridge
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FilterInputStream
import java.io.InputStream
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.util.Base64
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import okhttp3.Response as OkHttpResponse

/**
 * Lightweight NanoHTTPD LAN Cast Relay that serves either a local video file
 * or proxies a remote stream URL (including custom extension headers) on
 * `http://<local-lan-ip>:<port>/stream` for Smart TVs, DLNA, VLC, or phones on Wi-Fi.
 *
 * Parity with Android commit #677: announces `Content-Length` on whole-file and `HEAD` responses
 * so receivers can probe container size and seek into MKV/MP4 indexes without reading the full file.
 */
class LanStreamRelay(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build(),
) {
    private val lock = Any()

    @Volatile
    private var server: RelayHttpServer? = null

    private val routes = ConcurrentHashMap<String, Video>()

    @Volatile
    private var primaryToken: String? = null

    @Volatile
    var activeUrl: String? = null
        private set

    @Volatile
    var activeMimeType: String = "video/mp4"
        private set

    @Volatile
    var activeHlsFmp4: Boolean = false
        private set

    @Volatile
    var lastClientRequestAtMs: Long = 0L
        private set

    val isRunning: Boolean
        get() = server?.isAlive == true

    val registeredTokens: Set<String>
        get() = routes.keys.toSet()

    fun isIdleLongerThan(idleMs: Long): Boolean {
        if (!isRunning || lastClientRequestAtMs == 0L) return false
        return System.currentTimeMillis() - lastClientRequestAtMs >= idleMs
    }

    fun start(video: Video, preferredPort: Int = 0, targetHost: String? = null): Result<String> = runCatching {
        val localFile = File(video.videoUrl).takeIf { it.exists() && it.isFile }
        val (resolvedMime, resolvedFmp4) = if (localFile != null) {
            guessMimeType(localFile.extension) to false
        } else if (
            video.videoUrl.startsWith("http://", ignoreCase = true) ||
            video.videoUrl.startsWith("https://", ignoreCase = true)
        ) {
            probeRemoteMime(video)
        } else {
            guessMimeType(video.videoUrl.substringBefore('?').substringAfterLast('.', "")) to false
        }
        synchronized(lock) {
            ensureServerLocked(preferredPort)
            routes.clear()
            val token = UUID.randomUUID().toString().replace("-", "").take(12)
            routes[token] = video
            primaryToken = token
            activeMimeType = resolvedMime
            activeHlsFmp4 = resolvedFmp4
            val ext = extForMime(resolvedMime)
            val url = buildUrlLocked(token, targetHost, ext)
            activeUrl = url
            lastClientRequestAtMs = System.currentTimeMillis()
            url
        }
    }

    private fun probeRemoteMime(video: Video): Pair<String, Boolean> {
        val ext = video.videoUrl.substringBefore('?').substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext == "m3u8") return "application/vnd.apple.mpegurl" to false
        if (ext == "mpd") return "application/dash+xml" to false
        if (ext == "webm") return "video/webm" to false
        if (ext == "mkv") return "video/x-matroska" to false
        return runCatching {
            val reqBuilder = Request.Builder()
                .url(video.videoUrl)
                .get()
                .header("Range", "bytes=0-511")
            video.headers?.let { headers ->
                for (i in 0 until headers.size) {
                    val name = headers.name(i)
                    if (!name.equals("host", ignoreCase = true) && !name.equals("range", ignoreCase = true)) {
                        reqBuilder.header(name, headers.value(i))
                    }
                }
            }
            val probeClient = client.newBuilder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .build()
            probeClient.newCall(reqBuilder.build()).execute().use { resp ->
                val ct = resp.header("Content-Type")?.substringBefore(';')?.trim().orEmpty()
                val buf = ByteArray(512)
                val read = resp.body.byteStream().use { stream ->
                    var total = 0
                    while (total < buf.size) {
                        val n = stream.read(buf, total, buf.size - total)
                        if (n <= 0) break
                        total += n
                    }
                    total
                }
                val headText = if (read > 0) {
                    String(buf, 0, read, Charsets.UTF_8).trimStart('\uFEFF', ' ', '\t', '\r', '\n')
                } else {
                    ""
                }
                when {
                    ct.contains("mpegurl", ignoreCase = true) || headText.startsWith("#EXTM3U") ->
                        "application/vnd.apple.mpegurl" to headText.contains("#EXT-X-MAP")

                    ct.startsWith(
                        "video/",
                        ignoreCase = true,
                    ) || ct.equals("application/dash+xml", ignoreCase = true) ->
                        ct to false

                    else -> guessMimeType(ext) to false
                }
            }
        }.getOrElse {
            guessMimeType(ext) to false
        }
    }

    /**
     * Registers an additional video on the running relay under a unique `/stream/{token}` URL
     * without interrupting the currently playing stream (used by DLNA `SetNextAVTransportURI`).
     */
    fun register(video: Video, preferredPort: Int = 0): Result<Pair<String, String>> = runCatching {
        synchronized(lock) {
            ensureServerLocked(preferredPort)
            val token = UUID.randomUUID().toString().replace("-", "").take(12)
            routes[token] = video
            if (primaryToken == null) {
                primaryToken = token
                activeUrl = buildUrlLocked(token)
                activeMimeType = guessMimeType(
                    File(video.videoUrl).takeIf { it.exists() }?.extension
                        ?: video.videoUrl.substringBefore('?').substringAfterLast('.', ""),
                )
            }
            token to buildUrlLocked(token)
        }
    }

    fun unregister(token: String) {
        routes.remove(token)
    }

    private fun ensureServerLocked(preferredPort: Int) {
        if (server?.isAlive == true) return
        val safePort = if (preferredPort in 1..65535) preferredPort else 0
        val httpd = try {
            RelayHttpServer(routes, { primaryToken }, { activeHlsFmp4 }, client, safePort) {
                lastClientRequestAtMs = System.currentTimeMillis()
            }.also { it.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false) }
        } catch (_: Exception) {
            RelayHttpServer(routes, { primaryToken }, { activeHlsFmp4 }, client, 0) {
                lastClientRequestAtMs = System.currentTimeMillis()
            }.also { it.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false) }
        }
        require(httpd.listeningPort > 0) { "Failed to bind LAN relay port" }
        server = httpd
    }

    private fun buildUrlLocked(token: String, targetHost: String? = null, ext: String = ""): String {
        val port = server?.listeningPort ?: error("Relay not running")
        val ip = resolveLanIp(targetHost)
        val suffix = if (ext.isNotBlank()) ".$ext" else ""
        return "http://$ip:$port/stream/$token$suffix"
    }

    fun stop() {
        synchronized(lock) {
            stopLocked()
        }
    }

    private fun stopLocked() {
        runCatching { server?.stop() }
        server = null
        routes.clear()
        primaryToken = null
        activeUrl = null
    }

    private class RelayHttpServer(
        private val routes: ConcurrentHashMap<String, Video>,
        private val primaryTokenProvider: () -> String?,
        private val activeHlsFmp4Provider: () -> Boolean,
        private val client: OkHttpClient,
        port: Int = 0,
        private val onRequest: () -> Unit = {},
    ) : NanoHTTPD(port) {
        private val loggedFirstProxyTokens = ConcurrentHashMap.newKeySet<String>()

        override fun serve(session: IHTTPSession): Response {
            onRequest()
            if (session.method == Method.OPTIONS) {
                return newFixedLengthResponse(Response.Status.OK, MIME_PLAINTEXT, "").apply {
                    addHeader("Access-Control-Allow-Origin", "*")
                    addHeader("Access-Control-Allow-Methods", "GET, HEAD, OPTIONS")
                    addHeader("Access-Control-Allow-Headers", "Range, Content-Type, Accept, Origin")
                    addHeader("Access-Control-Max-Age", "86400")
                }
            }
            val uri = session.uri.orEmpty()
            val isProxy = uri.startsWith("/proxy/")
            val token = when {
                uri == "/stream" || uri == "/" -> primaryTokenProvider()
                uri.startsWith("/stream/") -> uri.removePrefix("/stream/").substringBefore('/').substringBefore('.')
                isProxy -> uri.removePrefix("/proxy/").substringBefore('/').substringBefore('.')
                else -> null
            }
            val video = token?.let { routes[it] }
                ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not found")
            if (!isProxy) {
                LogcatBridge.emit(
                    LogPriority.INFO,
                    "CastRelay",
                    "Serving ${session.method} $uri to ${session.remoteIpAddress}",
                )
            }
            val overrideUrl = if (isProxy) {
                val encoded = session.parameters["u"]?.firstOrNull()
                    ?: return newFixedLengthResponse(Response.Status.BAD_REQUEST, MIME_PLAINTEXT, "Missing u")
                runCatching {
                    String(Base64.getUrlDecoder().decode(encoded), Charsets.UTF_8)
                }.getOrNull()
                    ?: return newFixedLengthResponse(Response.Status.BAD_REQUEST, MIME_PLAINTEXT, "Invalid u")
            } else {
                null
            }
            val url = overrideUrl ?: video.videoUrl
            val localFile = if (overrideUrl == null) File(url) else null
            val isHead = session.method == Method.HEAD
            val mime: String
            val resp = if (localFile != null && localFile.exists() && localFile.isFile) {
                mime = guessMimeType(localFile.extension)
                serveLocalFile(session, localFile, mime, isHead)
            } else if (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
                mime = guessMimeType(url.substringBefore('?').substringAfterLast('.', ""))
                serveRemoteStream(session, video, mime, isHead, overrideUrl = overrideUrl, token = token)
            } else {
                mime = MIME_PLAINTEXT
                newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Unsupported stream source")
            }
            resp.addHeader("Access-Control-Allow-Origin", "*")
            resp.addHeader("Access-Control-Expose-Headers", "Content-Length, Content-Range, Accept-Ranges")
            resp.addHeader("Accept-Ranges", "bytes")
            if (mime != MIME_PLAINTEXT) {
                DlnaContentFeatures.responseHeaders(mime).forEach { (k, v) ->
                    resp.addHeader(k, v)
                }
            }
            return resp
        }

        private fun serveLocalFile(
            session: IHTTPSession,
            file: File,
            mime: String,
            isHead: Boolean,
        ): Response {
            val fileLen = file.length()
            val rangeHeader = session.headers["range"]
            val range = if (!rangeHeader.isNullOrBlank()) {
                resolveByteRange(rangeHeader, fileLen)
            } else {
                null
            }

            if (!rangeHeader.isNullOrBlank() && range == null) {
                val r = newFixedLengthResponse(
                    Response.Status.RANGE_NOT_SATISFIABLE,
                    MIME_PLAINTEXT,
                    "",
                )
                r.addHeader("Content-Range", "bytes */$fileLen")
                return r
            }

            // A HEAD probe only needs headers; NanoHTTPD still announces the exact Content-Length given.
            val stream: InputStream = if (isHead) {
                ByteArrayInputStream(ByteArray(0))
            } else {
                val fis = FileInputStream(file)
                if (range != null && range.first > 0L) {
                    skipFully(fis, range.first)
                }
                fis
            }

            return if (range != null) {
                val len = range.last - range.first + 1L
                val resp = newFixedLengthResponse(Response.Status.PARTIAL_CONTENT, mime, stream, len)
                resp.addHeader("Content-Range", "bytes ${range.first}-${range.last}/$fileLen")
                resp.addHeader("Content-Length", len.toString())
                resp
            } else if (fileLen >= 0L) {
                val resp = newFixedLengthResponse(Response.Status.OK, mime, stream, fileLen)
                resp.addHeader("Content-Length", fileLen.toString())
                resp
            } else {
                newChunkedResponse(Response.Status.OK, mime, stream)
            }
        }

        private fun serveRemoteStream(
            session: IHTTPSession,
            video: Video,
            fallbackMime: String,
            isHead: Boolean,
            overrideUrl: String? = null,
            token: String? = null,
        ): Response {
            val targetUrl = overrideUrl ?: video.videoUrl
            return runCatching {
                val reqBuilder = Request.Builder().url(targetUrl)
                if (isHead) {
                    reqBuilder.head()
                } else {
                    reqBuilder.get()
                }
                video.headers?.let { headers ->
                    for (i in 0 until headers.size) {
                        val name = headers.name(i)
                        if (!name.equals("host", ignoreCase = true) && !name.equals("range", ignoreCase = true)) {
                            reqBuilder.header(name, headers.value(i))
                        }
                    }
                }
                session.headers["range"]?.takeIf { it.isNotBlank() }?.let { range ->
                    reqBuilder.header("Range", range)
                }
                val upstream = client.newCall(reqBuilder.build()).execute()
                val contentType = upstream.header("Content-Type")?.takeIf { it.isNotBlank() } ?: fallbackMime
                val status = mapHttpStatus(upstream.code)
                val headerLen = upstream.header("Content-Length")?.toLongOrNull() ?: -1L
                val body = upstream.body
                val contentLength = if (headerLen >= 0L) headerLen else body.contentLength()
                val bufferedStream = if (!isHead && upstream.isSuccessful && token != null) {
                    BufferedInputStream(body.byteStream(), 8192)
                } else {
                    null
                }
                val peekHead = if (
                    bufferedStream != null &&
                    !contentType.startsWith("video/", ignoreCase = true)
                ) {
                    bufferedStream.mark(16)
                    val head = ByteArray(16)
                    val n = bufferedStream.read(head)
                    bufferedStream.reset()
                    if (n > 0) head.copyOf(n) else ByteArray(0)
                } else {
                    ByteArray(0)
                }
                val looksLikeM3u8Magic = peekHead.isNotEmpty() &&
                    String(peekHead, Charsets.UTF_8).trimStart('\uFEFF', ' ', '\t', '\r', '\n')
                        .startsWith("#EXTM3U")
                val isPlaylist = bufferedStream != null && (
                    contentType.contains("mpegurl", ignoreCase = true) ||
                        targetUrl.substringBefore('?').endsWith(".m3u8", ignoreCase = true) ||
                        looksLikeM3u8Magic
                    )
                if (isPlaylist && token != null && bufferedStream != null) {
                    LogcatBridge.emit(
                        LogPriority.INFO,
                        "CastRelay",
                        "Upstream ${upstream.code} ct=$contentType len=$contentLength for ${targetUrl.take(120)}",
                    )
                    val playlistText = bufferedStream.readBytes().toString(Charsets.UTF_8)
                    val baseUrl = upstream.request.url
                    upstream.close()
                    val rewritten = rewriteHlsPlaylist(playlistText, baseUrl, token)
                    return@runCatching newFixedLengthResponse(
                        Response.Status.OK,
                        "application/vnd.apple.mpegurl",
                        rewritten,
                    )
                }
                val isDisguisedSegment = overrideUrl != null &&
                    (
                        contentType.contains("text/html", ignoreCase = true) ||
                            contentType.contains("text/plain", ignoreCase = true) ||
                            contentType.startsWith("image/", ignoreCase = true) ||
                            contentType.contains("octet-stream", ignoreCase = true)
                        )
                val resolvedContentType = if (bufferedStream != null && isDisguisedSegment) {
                    val boxType = if (peekHead.size >= 8) {
                        String(peekHead, 4, 4, Charsets.US_ASCII)
                    } else {
                        ""
                    }
                    when {
                        boxType in setOf("ftyp", "styp", "moof", "sidx", "moov") -> "video/mp4"
                        peekHead.isNotEmpty() && (peekHead[0].toInt() and 0xFF) == 0x47 -> "video/mp2t"
                        else -> if (activeHlsFmp4Provider()) "video/mp4" else "video/mp2t"
                    }
                } else {
                    contentType
                }
                val shouldLogInfo = overrideUrl == null ||
                    !upstream.isSuccessful ||
                    (token != null && loggedFirstProxyTokens.add(token))
                if (shouldLogInfo) {
                    val magicHex = if (isDisguisedSegment && peekHead.isNotEmpty()) {
                        peekHead.take(8).joinToString("") { "%02x".format(it) }
                    } else {
                        ""
                    }
                    val sniffNote = if (resolvedContentType != contentType) {
                        " -> $resolvedContentType (magic=$magicHex)"
                    } else {
                        ""
                    }
                    LogcatBridge.emit(
                        LogPriority.INFO,
                        "CastRelay",
                        "Upstream ${upstream.code} ct=$contentType$sniffNote len=$contentLength " +
                            "for ${targetUrl.take(120)}",
                    )
                } else {
                    LogcatBridge.emit(
                        LogPriority.DEBUG,
                        "CastRelay",
                        "Upstream ${upstream.code} ct=$resolvedContentType len=$contentLength " +
                            "for ${targetUrl.take(120)}",
                    )
                }
                val resp = if (isHead) {
                    val empty = ByteArrayInputStream(ByteArray(0))
                    upstream.close()
                    if (contentLength >= 0L) {
                        newFixedLengthResponse(status, resolvedContentType, empty, contentLength).also {
                            it.addHeader("Content-Length", contentLength.toString())
                        }
                    } else {
                        newFixedLengthResponse(status, resolvedContentType, "")
                    }
                } else {
                    val stream = bufferedStream ?: body.byteStream()
                    val closingStream = ResponseClosingInputStream(stream, upstream)
                    if (contentLength >= 0L) {
                        newFixedLengthResponse(status, resolvedContentType, closingStream, contentLength).also {
                            it.addHeader("Content-Length", contentLength.toString())
                        }
                    } else {
                        newChunkedResponse(status, resolvedContentType, closingStream)
                    }
                }
                upstream.header("Content-Range")?.let { resp.addHeader("Content-Range", it) }
                resp
            }.getOrElse { err ->
                LogcatBridge.emit(
                    LogPriority.ERROR,
                    "CastRelay",
                    "Relay error for $targetUrl: ${err.message.orEmpty()}",
                )
                newFixedLengthResponse(
                    Response.Status.INTERNAL_ERROR,
                    MIME_PLAINTEXT,
                    "Relay error: ${err.message.orEmpty()}",
                )
            }
        }

        private fun rewriteHlsPlaylist(
            playlist: String,
            baseUrl: HttpUrl,
            token: String,
        ): String {
            fun proxyFor(raw: String): String {
                val resolved = baseUrl.resolve(raw)?.toString() ?: return raw
                val enc = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(resolved.toByteArray(Charsets.UTF_8))
                return "/proxy/$token?u=$enc"
            }
            val uriAttrRegex = Regex("""URI="([^"]+)"""")
            return playlist.lineSequence().joinToString("\n") { line ->
                val trimmed = line.trim()
                when {
                    trimmed.isEmpty() -> line

                    trimmed.startsWith("#") -> uriAttrRegex.replace(line) { m ->
                        """URI="${proxyFor(m.groupValues[1])}""""
                    }

                    else -> proxyFor(trimmed)
                }
            }
        }

        private fun skipFully(stream: InputStream, bytesToSkip: Long) {
            var remaining = bytesToSkip
            while (remaining > 0L) {
                val skipped = stream.skip(remaining)
                if (skipped > 0L) {
                    remaining -= skipped
                } else if (stream.read() == -1) {
                    break
                } else {
                    remaining -= 1L
                }
            }
        }

        private fun mapHttpStatus(code: Int): Response.IStatus = when (code) {
            200 -> Response.Status.OK
            206 -> Response.Status.PARTIAL_CONTENT
            403 -> Response.Status.FORBIDDEN
            404 -> Response.Status.NOT_FOUND
            416 -> Response.Status.RANGE_NOT_SATISFIABLE
            else -> if (code in 200..299) Response.Status.OK else Response.Status.INTERNAL_ERROR
        }
    }

    private class ResponseClosingInputStream(
        input: InputStream,
        private val response: OkHttpResponse,
    ) : FilterInputStream(input) {
        override fun close() {
            try {
                super.close()
            } finally {
                runCatching { response.close() }
            }
        }
    }

    companion object {
        fun guessMimeType(ext: String): String = when (ext.lowercase(Locale.ROOT)) {
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "avi" -> "video/x-msvideo"
            "mov" -> "video/quicktime"
            "m3u8" -> "application/vnd.apple.mpegurl"
            "mpd" -> "application/dash+xml"
            "ts" -> "video/mp2t"
            else -> "video/mp4"
        }

        fun extForMime(mime: String): String = when (mime.substringBefore(';').trim().lowercase(Locale.ROOT)) {
            "application/vnd.apple.mpegurl", "application/x-mpegurl" -> "m3u8"
            "application/dash+xml" -> "mpd"
            "video/x-matroska" -> "mkv"
            "video/webm" -> "webm"
            "video/x-msvideo" -> "avi"
            "video/quicktime" -> "mov"
            "video/mp2t" -> "ts"
            else -> "mp4"
        }

        /**
         * Resolves an HTTP `Range: bytes=...` header against [fileLength], clamping the end byte
         * so receivers are never promised more bytes than the file contains (Android commit #677).
         */
        fun resolveByteRange(rangeHeader: String, fileLength: Long): LongRange? {
            if (fileLength <= 0L) return null
            val trimmed = rangeHeader.trim()
            if (!trimmed.startsWith("bytes=", ignoreCase = true)) return null
            val spec = trimmed.substring(6).substringBefore(',').trim()
            val dashIdx = spec.indexOf('-')
            if (dashIdx < 0) return null
            val startStr = spec.substring(0, dashIdx).trim()
            val endStr = spec.substring(dashIdx + 1).trim()
            return if (startStr.isEmpty()) {
                val suffix = endStr.toLongOrNull() ?: return null
                if (suffix <= 0L) return null
                val start = (fileLength - suffix).coerceAtLeast(0L)
                start..(fileLength - 1L)
            } else {
                val start = startStr.toLongOrNull() ?: return null
                if (start < 0L || start >= fileLength) return null
                val end = if (endStr.isEmpty()) {
                    fileLength - 1L
                } else {
                    (endStr.toLongOrNull() ?: return null).coerceAtMost(fileLength - 1L)
                }
                if (start > end) null else start..end
            }
        }

        private fun probeOutboundIp(host: String, port: Int): String? = runCatching {
            DatagramSocket().use { socket ->
                socket.connect(InetAddress.getByName(host), port)
                val local = socket.localAddress
                if (local is Inet4Address && !local.isLoopbackAddress && !local.isAnyLocalAddress) {
                    local.hostAddress
                } else {
                    null
                }
            }
        }.getOrNull()

        fun resolveLanIp(targetHost: String? = null): String {
            if (!targetHost.isNullOrBlank()) {
                probeOutboundIp(targetHost, 8009)?.let { return it }
            }
            probeOutboundIp("8.8.8.8", 53)?.let { return it }
            var fallbackSiteLocal: String? = null
            val virtualTokens = listOf("virtual", "vbox", "vmware", "wsl", "hyper-v", "docker", "vpn", "loopback")
            runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces()
                while (interfaces.hasMoreElements()) {
                    val iface = interfaces.nextElement()
                    if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                    val desc = "${iface.name} ${iface.displayName}".lowercase(Locale.ROOT)
                    if (virtualTokens.any { desc.contains(it) }) continue
                    val addrs = iface.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                            val host = addr.hostAddress ?: continue
                            if (addr.isSiteLocalAddress) {
                                if (host.startsWith("192.168.") || host.startsWith("10.")) {
                                    return host
                                }
                                if (fallbackSiteLocal == null) fallbackSiteLocal = host
                            }
                        }
                    }
                }
            }
            return fallbackSiteLocal
                ?: runCatching { InetAddress.getLocalHost().hostAddress }.getOrNull()
                ?: "127.0.0.1"
        }
    }
}
