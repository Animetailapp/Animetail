package eu.kanade.tachiyomi.data.download.anime

import java.io.IOException

/**
 * Exception raised when the local download stream relay fails while forwarding upstream data.
 */
class StreamRelayException(message: String, cause: Throwable? = null) : IOException(message, cause)

/**
 * Pure JVM helper coordinating download stream relay headers and retry state matching Android's `DownloadStreamRelay`.
 */
class DownloadStreamRelay(
    private val upstreamUrl: String,
    private val headers: Map<String, String> = emptyMap(),
) {
    @Volatile
    var bytesForwarded: Long = 0L
        private set

    @Volatile
    var lastFailure: StreamRelayException? = null
        private set

    fun buildRequestHeaders(rangeStart: Long = 0L): Map<String, String> = buildMap {
        putAll(headers)
        if (rangeStart > 0L) {
            put("Range", "bytes=$rangeStart-")
        }
    }

    fun recordBytes(count: Long) {
        if (count > 0L) bytesForwarded += count
    }

    fun recordFailure(message: String, cause: Throwable? = null): StreamRelayException =
        StreamRelayException("$message ($upstreamUrl)", cause).also { lastFailure = it }

    fun reset() {
        bytesForwarded = 0L
        lastFailure = null
    }
}
