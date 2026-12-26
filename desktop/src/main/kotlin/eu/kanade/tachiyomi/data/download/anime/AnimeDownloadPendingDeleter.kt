package eu.kanade.tachiyomi.data.download.anime

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Pure JVM deferred episode deletion queue matching Android's `AnimeDownloadPendingDeleter`.
 */
class AnimeDownloadPendingDeleter(
    private val file: File,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    @Serializable
    data class PendingEpisodeEntry(
        val animeId: Long,
        val episodeId: Long,
        val sourceName: String,
        val animeTitle: String,
        val episodeName: String,
    )

    @Synchronized
    fun addEpisodes(entries: List<PendingEpisodeEntry>) {
        if (entries.isEmpty()) return
        val current = getPendingEntries().toMutableMap()
        entries.forEach { current[it.episodeId] = it }
        save(current)
    }

    @Synchronized
    fun getPendingEntries(): Map<Long, PendingEpisodeEntry> {
        if (!file.exists()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<Long, PendingEpisodeEntry>>(file.readText())
        }.getOrDefault(emptyMap())
    }

    @Synchronized
    fun consumeAll(): List<PendingEpisodeEntry> {
        val entries = getPendingEntries().values.toList()
        if (file.exists()) file.delete()
        return entries
    }

    private fun save(data: Map<Long, PendingEpisodeEntry>) {
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(json.encodeToString(data))
        }
    }
}
