package eu.kanade.tachiyomi.ui.player.cast.dlna

import android.content.ContentResolver
import android.net.Uri
import android.webkit.MimeTypeMap
import eu.kanade.tachiyomi.ui.player.cache.ByteRange
import eu.kanade.tachiyomi.ui.player.cache.endFor
import fi.iki.elonen.NanoHTTPD
import java.io.ByteArrayInputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.net.URLConnection
import java.util.UUID

internal class DlnaFileServer(
    private val address: String,
    private val resolver: ContentResolver,
    private val uri: Uri,
) : NanoHTTPD(address, 0) {
    val mimeType = resolver.getType(uri)?.takeIf { it.startsWith("video/") }
        ?: URLConnection.guessContentTypeFromName(uri.lastPathSegment)
        ?: "video/mp4"
    private val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType) ?: "mp4"
    private val path = "/${UUID.randomUUID()}/video.$extension"
    private val length = resolver.openAssetFileDescriptor(uri, "r")?.use { it.length }
        ?.takeIf { it > 0 } ?: throw IOException("Video file has no known length")
    val url get() = "http://$address:$listeningPort$path"

    override fun serve(session: IHTTPSession): Response {
        if (session.uri != path) return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "")
        if (session.method != Method.GET && session.method != Method.HEAD) {
            return newFixedLengthResponse(Response.Status.METHOD_NOT_ALLOWED, MIME_PLAINTEXT, "")
        }
        val header = session.headers["range"]
        val range = header?.let(ByteRange::parse)
        if (header != null && (range == null || range.start >= length)) {
            return newFixedLengthResponse(Response.Status.RANGE_NOT_SATISFIABLE, MIME_PLAINTEXT, "").apply {
                addHeader("Content-Range", "bytes */$length")
            }
        }

        val start = range?.start ?: 0L
        val end = range.endFor(length)
        val status = if (range == null) Response.Status.OK else Response.Status.PARTIAL_CONTENT
        val stream = if (session.method == Method.HEAD) {
            ByteArrayInputStream(ByteArray(0))
        } else {
            try {
                openAt(start)
            } catch (_: IOException) {
                return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "")
            }
        }

        val features = DlnaContentFeatures.responseHeaders(mimeType)
        return newFixedLengthResponse(status, mimeType, stream, end - start + 1).apply {
            addHeader("Accept-Ranges", "bytes")
            features.forEach { (name, value) -> addHeader(name, value) }
            if (range != null) addHeader("Content-Range", "bytes $start-$end/$length")
        }
    }

    private fun openAt(start: Long): InputStream {
        val stream = resolver.openInputStream(uri) ?: throw IOException("Video file could not open")
        try {
            var remaining = start
            while (remaining > 0) {
                val skipped = stream.skip(remaining)
                if (skipped > 0) {
                    remaining -= skipped
                } else if (stream.read() == -1) {
                    throw EOFException()
                } else {
                    remaining--
                }
            }
            return stream
        } catch (e: Exception) {
            stream.close()
            throw e
        }
    }
}
