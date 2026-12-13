package eu.kanade.tachiyomi.data.download.anime

import okhttp3.HttpUrl
import java.util.concurrent.CancellationException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Future

/**
 * Downloads the next segments of an HLS playlist while FFmpeg reads the current one. FFmpeg fetches
 * segments one at a time, so a host that takes seconds to answer each request slows the whole
 * download down to that pace.
 *
 * Segments are kept in memory until FFmpeg asks for them, at most [segmentsAhead] per playlist read.
 * A segment that fails to download ahead is fetched again by FFmpeg's own request.
 *
 * @param fetch downloads a whole segment.
 */
internal class HlsSegmentReadAhead(
    private val executor: ExecutorService,
    private val segmentsAhead: Int,
    private val fetch: (HttpUrl) -> ByteArray,
) {

    private val nextSegments = ConcurrentHashMap<HttpUrl, List<HttpUrl>>()
    private val fetched = ConcurrentHashMap<HttpUrl, Future<ByteArray>>()

    /** Records the segments of a media playlist, in playback order. */
    fun addPlaylist(segments: List<HttpUrl>) {
        segments.forEachIndexed { index, segment ->
            nextSegments[segment] = segments.subList(index + 1, minOf(index + 1 + segmentsAhead, segments.size))
        }
    }

    /**
     * Starts downloading the segments after [segment] that aren't downloaded yet, and returns
     * [segment] itself if it was downloaded ahead, waiting for it when it is still downloading.
     * Returns null when it wasn't, or when downloading it ahead failed.
     */
    fun take(segment: HttpUrl): ByteArray? {
        nextSegments[segment]?.forEach { next ->
            fetched.computeIfAbsent(next) { executor.submit<ByteArray> { fetch(next) } }
        }
        val future = fetched.remove(segment) ?: return null
        return try {
            future.get()
        } catch (e: ExecutionException) {
            null
        } catch (e: CancellationException) {
            null
        }
    }

    fun clear() {
        fetched.values.forEach { it.cancel(true) }
        fetched.clear()
    }
}
