package eu.kanade.tachiyomi.data.download.anime

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Pure JVM downloaded episode index cache matching Android's `AnimeDownloadCache`.
 */
class AnimeDownloadCache(private val provider: AnimeDownloadProvider) {
    private val index = ConcurrentHashMap<String, MutableSet<String>>()
    private val _changes = MutableStateFlow(0L)
    val changes: StateFlow<Long> = _changes.asStateFlow()

    fun isEpisodeDownloaded(sourceName: String, animeTitle: String, episodeName: String): Boolean {
        val key = cacheKey(sourceName, animeTitle)
        return index[key]?.contains(AnimeDownloadProvider.sanitizeSegment(episodeName)) == true
    }

    fun getDownloadCount(sourceName: String, animeTitle: String): Int =
        index[cacheKey(sourceName, animeTitle)]?.size ?: 0

    fun addEpisode(sourceName: String, animeTitle: String, episodeName: String) {
        val key = cacheKey(sourceName, animeTitle)
        index.computeIfAbsent(key) { ConcurrentHashMap.newKeySet() }
            .add(AnimeDownloadProvider.sanitizeSegment(episodeName))
        notifyChange()
    }

    fun removeEpisode(sourceName: String, animeTitle: String, episodeName: String) {
        val key = cacheKey(sourceName, animeTitle)
        if (index[key]?.remove(AnimeDownloadProvider.sanitizeSegment(episodeName)) == true) {
            notifyChange()
        }
    }

    fun removeAnime(sourceName: String, animeTitle: String) {
        if (index.remove(cacheKey(sourceName, animeTitle)) != null) {
            notifyChange()
        }
    }

    fun invalidate() {
        index.clear()
        val root = provider.getDownloadsDir()
        if (root.isDirectory) {
            root.listFiles(File::isDirectory).orEmpty().forEach { sourceDir ->
                sourceDir.listFiles(File::isDirectory).orEmpty().forEach { animeDir ->
                    val episodes = ConcurrentHashMap.newKeySet<String>()
                    animeDir.listFiles(File::isDirectory).orEmpty().forEach { epDir ->
                        episodes.add(epDir.name)
                    }
                    if (episodes.isNotEmpty()) {
                        index[cacheKey(sourceDir.name, animeDir.name)] = episodes
                    }
                }
            }
        }
        notifyChange()
    }

    private fun cacheKey(sourceName: String, animeTitle: String): String =
        "${AnimeDownloadProvider.sanitizeSegment(sourceName)}|${AnimeDownloadProvider.sanitizeSegment(animeTitle)}"

    private fun notifyChange() {
        _changes.value = _changes.value + 1L
    }
}
