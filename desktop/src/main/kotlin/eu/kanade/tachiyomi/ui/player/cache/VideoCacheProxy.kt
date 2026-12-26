package eu.kanade.tachiyomi.ui.player.cache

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

    fun clearAll() {
        store?.clear()
    }

    fun clearFinishedEpisodes(sourceId: Long, episodeUrls: List<String>) {
        val prefixes = episodeUrls.map { "$sourceId|$it" }.toSet()
        store?.clearOwned { owner -> owner in prefixes }
    }
}
