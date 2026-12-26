package eu.kanade.tachiyomi.util

import eu.kanade.tachiyomi.ui.player.cache.ByteRange
import fi.iki.elonen.NanoHTTPD
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FilterInputStream
import java.io.InputStream
import java.net.URI
import java.net.URLConnection
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Pure-JVM desktop adaptation of Android `LocalHttpServer` backed by `NanoHTTPD`
 * for serving local downloaded media with full HTTP byte-range support (e.g. casting).
 */
class LocalHttpServer(port: Int) : NanoHTTPD(port) {

    constructor(port: String) : this(port.toInt())

    companion object {
        const val FILE_PATH = "/file"

        fun isFileUrl(url: String): Boolean = runCatching { URI(url).path == FILE_PATH }.getOrDefault(false)
    }

    private val openStreams = AtomicInteger()

    @Volatile
    private var lastActivityMs = System.currentTimeMillis()

    fun isIdle(idleMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean =
        openStreams.get() == 0 && nowMs - lastActivityMs >= idleMs

    override fun serve(session: IHTTPSession): Response {
        lastActivityMs = System.currentTimeMillis()
        val uriParam = session.parameters["uri"]?.firstOrNull() ?: return newFixedLengthResponse(
            Response.Status.BAD_REQUEST,
            "text/plain",
            "Missing uri parameter",
        )

        val file = runCatching {
            if (uriParam.startsWith("file:")) File(URI(uriParam)) else File(uriParam)
        }.getOrNull() ?: return newFixedLengthResponse(
            Response.Status.BAD_REQUEST,
            "text/plain",
            "Invalid URI",
        )

        if (!file.exists() || !file.isFile) {
            return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "File not found")
        }

        val mimeType = URLConnection.guessContentTypeFromName(file.name) ?: "application/octet-stream"
        val fileLength = file.length()
        val range = session.headers["range"]?.let { ByteRange.resolve(it, fileLength) }
        val inputStream = if (session.method == Method.HEAD) {
            ByteArrayInputStream(ByteArray(0))
        } else {
            runCatching { tracked(FileInputStream(file)) }
                .onFailure { logcat(LogPriority.ERROR, it) { "Can't open $file" } }
                .getOrNull() ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "File not found")
        }

        val response = when {
            range != null -> {
                skipFully(inputStream, range.first)
                newFixedLengthResponse(
                    Response.Status.PARTIAL_CONTENT,
                    mimeType,
                    inputStream,
                    range.last - range.first + 1,
                ).apply { addHeader("Content-Range", "bytes ${range.first}-${range.last}/$fileLength") }
            }

            fileLength > 0L -> newFixedLengthResponse(Response.Status.OK, mimeType, inputStream, fileLength)

            else -> newChunkedResponse(Response.Status.OK, mimeType, inputStream)
        }
        return withCorsHeaders(response)
    }

    private fun withCorsHeaders(response: Response): Response = response.apply {
        addHeader("Accept-Ranges", "bytes")
        addHeader("Access-Control-Allow-Origin", "*")
        addHeader("Access-Control-Expose-Headers", "Content-Range, Content-Length, Accept-Ranges")
    }

    private fun skipFully(stream: InputStream, bytes: Long) {
        var remaining = bytes
        while (remaining > 0L) {
            val skipped = stream.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
            } else {
                if (stream.read() == -1) break
                remaining--
            }
        }
    }

    private fun tracked(stream: InputStream): InputStream {
        openStreams.incrementAndGet()
        return object : FilterInputStream(stream) {
            private val closed = AtomicBoolean()

            override fun read(): Int = super.read().also { lastActivityMs = System.currentTimeMillis() }

            override fun read(b: ByteArray, off: Int, len: Int): Int =
                super.read(b, off, len).also { lastActivityMs = System.currentTimeMillis() }

            override fun close() {
                if (closed.compareAndSet(false, true)) openStreams.decrementAndGet()
                super.close()
            }
        }
    }
}
