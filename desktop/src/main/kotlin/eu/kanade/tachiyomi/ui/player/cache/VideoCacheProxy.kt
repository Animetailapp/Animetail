package eu.kanade.tachiyomi.ui.player.cache

import kotlinx.coroutines.CoroutineScope
import okhttp3.HttpUrl
import java.io.File

/**
 * Pure JVM coordinator managing a [VideoCacheStore] instance matching Android's `VideoCacheProxy`.
 */
object VideoCacheProxy {
    @Volatile
    private var store: VideoCacheStore? = null

    fun init(cacheDir: File, maxBytes: () -> Long): VideoCacheStore {
        return store ?: synchronized(this) {
            store ?: VideoCacheStore(cacheDir, maxBytes).also { store = it }
        }
    }

    fun getStore(): VideoCacheStore? = store

    fun parseByteRange(header: String): ByteRange? = ByteRange.parse(header)

    fun isHlsPlaylist(contentType: String?, url: HttpUrl): Boolean = HlsPlaylist.isPlaylist(contentType, url)

    fun isLoopbackUrl(url: String): Boolean = url.isLoopbackUrl()

    fun openCachedRangeStream(
        resource: VideoCacheStore.Resource,
        length: Long,
        start: Long,
        endInclusive: Long,
        openUpstream: (offset: Long) -> UpstreamBody,
    ): CachedRangeStream = CachedRangeStream(
        resource = resource,
        length = length,
        start = start,
        endInclusive = endInclusive,
        openUpstream = openUpstream,
    )

    fun createSegmentPrefetcher(
        scope: CoroutineScope,
        maxAhead: Int = 3,
        fetchSegment: suspend (String) -> Unit,
    ): SegmentPrefetcher = SegmentPrefetcher(
        scope = scope,
        maxAhead = maxAhead,
        fetchSegment = fetchSegment,
    )

    fun clearAll() {
        store?.clear()
    }

    fun clearFinishedEpisodes(sourceId: Long, episodeUrls: List<String>) {
        val prefixes = episodeUrls.map { "$sourceId|$it" }.toSet()
        store?.clearOwned { owner -> owner in prefixes }
    }
}
