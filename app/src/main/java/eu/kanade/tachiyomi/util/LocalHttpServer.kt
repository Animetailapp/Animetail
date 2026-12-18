package eu.kanade.tachiyomi.util

import android.annotation.SuppressLint
import android.content.ContentResolver
import android.net.Uri
import eu.kanade.tachiyomi.ui.player.cache.ByteRange
import fi.iki.elonen.NanoHTTPD
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.FilterInputStream
import java.io.InputStream
import java.net.URI
import java.net.URLConnection
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class LocalHttpServer(
    port: String,
    private val contentResolver: ContentResolver,
) : NanoHTTPD(port.toInt()) {

    companion object {
        const val FILE_PATH = "/file"

        /** Whether [url] asks this server for a file, as cast devices do for downloaded episodes. */
        fun isFileUrl(url: String): Boolean = runCatching { URI(url).path == FILE_PATH }.getOrDefault(false)
    }

    private val openStreams = AtomicInteger()

    @Volatile
    private var lastActivityMs = System.currentTimeMillis()

    /** True when nothing streams and the last request or read is older than [idleMs]. */
    fun isIdle(idleMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean =
        openStreams.get() == 0 && nowMs - lastActivityMs >= idleMs

    @SuppressLint("Recycle")
    override fun serve(session: IHTTPSession): Response {
        lastActivityMs = System.currentTimeMillis()
        val params = session.parameters
        val uriParam = params["uri"]?.get(0) ?: return newFixedLengthResponse(
            Response.Status.BAD_REQUEST,
            "text/plain",
            "Missing uri parameter",
        )

        val uri = try {
            Uri.parse(uriParam)
        } catch (e: Exception) {
            return newFixedLengthResponse(Response.Status.BAD_REQUEST, "text/plain", "Invalid URI")
        }

        val mimeType = URLConnection.guessContentTypeFromName(uri.toString()) ?: "application/octet-stream"

        val fileLength = try {
            contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        } catch (e: Exception) {
            return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "File not found")
        }

        val rangeHeader = session.headers["range"]
        // An unclamped end would announce more bytes than the file has and leave the receiver waiting.
        val range = rangeHeader?.let { ByteRange.resolve(it, fileLength) }
        if (range != null) {
            try {
                val inputStream = contentResolver.openInputStream(uri)?.let(::tracked)
                if (inputStream != null) {
                    skipFully(inputStream, range.first)
                    val length = range.last - range.first + 1
                    val response =
                        newFixedLengthResponse(Response.Status.PARTIAL_CONTENT, mimeType, inputStream, length)
                    response.addHeader("Content-Range", "bytes ${range.first}-${range.last}/$fileLength")
                    return withCorsHeaders(response)
                }
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Error processing Range header" }
            }
        }

        val inputStream = contentResolver.openInputStream(uri)?.let(::tracked)
        return if (inputStream != null) {
            val response = newChunkedResponse(Response.Status.OK, mimeType, inputStream)
            withCorsHeaders(response)
        } else {
            newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "File not found")
        }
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

    // A TV can hold a stream open for minutes while it plays; the server counts as busy until it closes.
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
