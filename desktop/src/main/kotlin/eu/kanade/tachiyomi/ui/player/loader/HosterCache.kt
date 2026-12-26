package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Hoster

/**
 * 1:1 desktop port of Android's `eu.kanade.tachiyomi.ui.player.loader.HosterCache`.
 */
class HosterCache<T>(
    private val ttlMs: Long = DEFAULT_TTL_MS,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
    private val nowMs: () -> Long = System::currentTimeMillis,
) {
    private data class Entry<T>(val value: T, val storedAtMs: Long)

    private val entries = object : LinkedHashMap<String, Entry<T>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry<T>>?): Boolean =
            size > maxEntries
    }

    @Synchronized
    fun get(key: String): T? {
        val entry = entries[key] ?: return null
        if (nowMs() - entry.storedAtMs > ttlMs) {
            entries.remove(key)
            return null
        }
        return entry.value
    }

    @Synchronized
    fun put(key: String, value: T) {
        entries[key] = Entry(value = value, storedAtMs = nowMs())
    }

    @Synchronized
    fun remove(key: String) {
        entries.remove(key)
    }

    @Synchronized
    fun clear() {
        entries.clear()
    }

    companion object {
        const val DEFAULT_TTL_MS = 10L * 60L * 1000L
        const val DEFAULT_MAX_ENTRIES = 64

        fun cacheKey(sourceId: Long, episodeUrl: String): String = "$sourceId|$episodeUrl"

        fun hosterNames(hosters: List<Hoster>): List<String> =
            hosters.map { it.hosterName }.filter { it.isNotBlank() }.distinct()
    }
}
