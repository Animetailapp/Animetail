package eu.kanade.tachiyomi.data.download.anime

import eu.kanade.tachiyomi.data.download.LegacyDownloadStore
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Pure JVM persistent anime download queue store matching Android's `AnimeDownloadStore`.
 */
class AnimeDownloadStore(
    private val file: File,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    @Serializable
    private data class StoredAnimeDownload(
        val sourceId: Long,
        val sourceName: String,
        val animeId: Long,
        val animeTitle: String,
        val episodeId: Long,
        val episodeName: String,
        val episodeNumber: Float,
        val automatic: Boolean,
    )

    @Synchronized
    fun add(download: AnimeDownload) {
        val current = loadRaw().toMutableMap()
        current[download.episodeId] = download.toStored()
        saveRaw(current)
    }

    @Synchronized
    fun addAll(downloads: List<AnimeDownload>) {
        if (downloads.isEmpty()) return
        val current = loadRaw().toMutableMap()
        downloads.forEach { current[it.episodeId] = it.toStored() }
        saveRaw(current)
    }

    @Synchronized
    fun remove(download: AnimeDownload) {
        val current = loadRaw().toMutableMap()
        if (current.remove(download.episodeId) != null) saveRaw(current)
    }

    @Synchronized
    fun clear() {
        if (file.exists()) file.delete()
    }

    @Synchronized
    fun restore(): List<AnimeDownload> {
        val legacyFile = file.parentFile?.let { File(it, "download_queue.json") }
        if (legacyFile != null && legacyFile != file && legacyFile.exists()) {
            LegacyDownloadStore.migrateEntries(
                legacyFile = legacyFile,
                targetFile = file,
                belongsHere = { payload -> payload.contains("\"episodeId\"") || payload.contains("\"animeId\"") },
            )
        }
        return loadRaw().values.map {
            AnimeDownload(
                sourceId = it.sourceId,
                sourceName = it.sourceName,
                animeId = it.animeId,
                animeTitle = it.animeTitle,
                episodeId = it.episodeId,
                episodeName = it.episodeName,
                episodeNumber = it.episodeNumber,
                automatic = it.automatic,
            )
        }
    }

    private fun loadRaw(): Map<Long, StoredAnimeDownload> {
        if (!file.exists()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<Long, StoredAnimeDownload>>(file.readText())
        }.getOrDefault(emptyMap())
    }

    private fun saveRaw(data: Map<Long, StoredAnimeDownload>) {
        runCatching {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(json.encodeToString(data))
            if (!tmp.renameTo(file)) {
                file.writeText(json.encodeToString(data))
                tmp.delete()
            }
        }
    }

    private fun AnimeDownload.toStored() = StoredAnimeDownload(
        sourceId = sourceId,
        sourceName = sourceName,
        animeId = animeId,
        animeTitle = animeTitle,
        episodeId = episodeId,
        episodeName = episodeName,
        episodeNumber = episodeNumber,
        automatic = automatic,
    )
}
