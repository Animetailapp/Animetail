package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.ui.player.settings.HOSTER_CACHE_DURATIONS
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Pure JVM persistent hoster cache store matching Android's `HosterCacheStore`.
 */
class HosterCacheStore(
    private val file: File,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    val memoryCache: HosterCache<List<Hoster>> = HosterCache()
    val pendingHosters: PendingHosters = PendingHosters()

    fun availableCacheDurationsMinutes(): List<Int> = HOSTER_CACHE_DURATIONS

    fun prioritizeHosters(
        hosters: List<Hoster>,
        priorityKeywords: String,
        disabledKeywords: String = "",
    ): List<Hoster> = HosterPriority(priorityKeywords, disabledKeywords).sort(hosters) { it.hosterName }

    fun prioritizeVideos(
        videos: List<Video>,
        orderRaw: String,
        disabledRaw: String = "",
    ): List<Video> = VideoOptionPriority(orderRaw, disabledRaw).sort(videos)

    suspend fun loadEpisodeLinks(source: AnimeSource, episode: SEpisode): List<Video> =
        EpisodeLoader.getLinks(source, episode)

    suspend fun loadHostersTracked(
        source: AnimeSource,
        episode: SEpisode,
        stateWriter: HosterStateWriter? = null,
    ): List<Hoster> = HosterLoader.loadHosters(source, episode, stateWriter)

    fun createNextEpisodePreloader(scope: CoroutineScope): NextEpisodePreloader =
        NextEpisodePreloader(scope)

    @Synchronized
    fun load(): Map<String, String> {
        if (!file.exists()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, String>>(file.readText())
        }.getOrDefault(emptyMap())
    }

    @Synchronized
    fun save(entries: Map<String, String>) {
        runCatching {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(json.encodeToString(entries))
            if (!tmp.renameTo(file)) {
                file.writeText(json.encodeToString(entries))
                tmp.delete()
            }
        }
    }

    @Synchronized
    fun clear() {
        memoryCache.clear()
        pendingHosters.clear()
        if (file.exists()) file.delete()
    }
}
