package eu.kanade.tachiyomi.util

import android.annotation.SuppressLint
import android.content.ContentResolver
import android.net.Uri
import eu.kanade.tachiyomi.ui.player.cache.ByteRange
import fi.iki.elonen.NanoHTTPD
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.ByteArrayInputStream
import java.io.FilterInputStream
import java.io.InputStream
import java.net.URI
import java.net.URLConnection
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class LocalHttpServer(
    port: String,
    private val contentResolver: ContentResolver,
    private val registry: LocalFileRegistry = LocalFileRegistry.shared,
    /** The only address it answers at, or null for all the ones of the device. */
    address: String? = null,
) : NanoHTTPD(address, port.toInt()) {

    companion object {
        const val FILE_PATH = "/file"

        /** Whether [url] asks this server for a file, as cast devices do for downloaded episodes. */
        fun isFileUrl(url: String): Boolean =
            runCatching { URI(url).path.startsWith("$FILE_PATH/") }.getOrDefault(false)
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
        val file = session.uri.takeIf { it.startsWith("$FILE_PATH/") }
            ?.removePrefix("$FILE_PATH/")
            ?.let(registry::find)
            ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "File not found")

        val uri = Uri.parse(file.uri)
        val mimeType = file.mimeType
            ?: URLConnection.guessContentTypeFromName(file.uri)
            ?: "application/octet-stream"

        val fileLength = try {
            contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        } catch (e: Exception) {
            return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "File not found")
        }

        // Sending the whole file instead would hand the receiver the start of the video as its end.
        if (session.headers["range"]?.let { ByteRange.startsPastEnd(it, fileLength) } == true) {
            val response = newFixedLengthResponse(Response.Status.RANGE_NOT_SATISFIABLE, "text/plain", "")
            response.addHeader("Content-Range", "bytes */$fileLength")
            return withCorsHeaders(response)
        }

        // An unclamped end would announce more bytes than the file has and leave the receiver waiting.
        val range = session.headers["range"]?.let { ByteRange.resolve(it, fileLength) }
        // A probe only needs the headers; NanoHTTPD still announces the length it is given.
        val inputStream = if (session.method == Method.HEAD) {
            ByteArrayInputStream(ByteArray(0))
        } else {
            try {
                contentResolver.openInputStream(uri)?.let(::tracked)
            } catch (e: Exception) {
                logcat(LogPriority.ERROR, e) { "Can't open $uri" }
                null
            } ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "File not found")
        }

        val response = when {
            range != null -> {
                skipFully(inputStream, range.first)
                newFixedLengthResponse(
                    Response.Status.PARTIAL_CONTENT,
                    mimeType,
                    inputStream,
                    range.last - range.first + 1,
                )
                    .apply { addHeader("Content-Range", "bytes ${range.first}-${range.last}/$fileLength") }
            }

            // Receivers probe with HEAD or a plain GET first; without a length they can't seek to the
            // index at the end of an MKV and read the whole file before playing.
            fileLength > 0 -> newFixedLengthResponse(Response.Status.OK, mimeType, inputStream, fileLength)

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
