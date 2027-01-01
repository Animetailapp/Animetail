package eu.kanade.tachiyomi.data.download.manga

import eu.kanade.tachiyomi.data.download.LegacyDownloadStore
import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Pure JVM persistent manga download queue store matching Android's `MangaDownloadStore`.
 */
class MangaDownloadStore(
    private val file: File,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    @Serializable
    private data class StoredMangaDownload(
        val sourceId: Long,
        val sourceName: String,
        val mangaId: Long,
        val mangaTitle: String,
        val chapterId: Long,
        val chapterName: String,
        val chapterNumber: Float,
    )

    @Synchronized
    fun add(download: MangaDownload) {
        val current = loadRaw().toMutableMap()
        current[download.chapterId] = download.toStored()
        saveRaw(current)
    }

    @Synchronized
    fun addAll(downloads: List<MangaDownload>) {
        if (downloads.isEmpty()) return
        val current = loadRaw().toMutableMap()
        downloads.forEach { current[it.chapterId] = it.toStored() }
        saveRaw(current)
    }

    @Synchronized
    fun remove(download: MangaDownload) {
        val current = loadRaw().toMutableMap()
        if (current.remove(download.chapterId) != null) saveRaw(current)
    }

    @Synchronized
    fun clear() {
        if (file.exists()) file.delete()
    }

    @Synchronized
    fun restore(): List<MangaDownload> {
        val legacyFile = file.parentFile?.let { File(it, "download_queue.json") }
        if (legacyFile != null && legacyFile != file && legacyFile.exists()) {
            LegacyDownloadStore.migrateEntries(
                legacyFile = legacyFile,
                targetFile = file,
                belongsHere = { payload -> payload.contains("\"chapterId\"") || payload.contains("\"mangaId\"") },
            )
        }
        return loadRaw().values.map {
            MangaDownload(
                sourceId = it.sourceId,
                sourceName = it.sourceName,
                mangaId = it.mangaId,
                mangaTitle = it.mangaTitle,
                chapterId = it.chapterId,
                chapterName = it.chapterName,
                chapterNumber = it.chapterNumber,
            )
        }
    }

    private fun loadRaw(): Map<Long, StoredMangaDownload> {
        if (!file.exists()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<Long, StoredMangaDownload>>(file.readText())
        }.getOrDefault(emptyMap())
    }

    private fun saveRaw(data: Map<Long, StoredMangaDownload>) {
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

    private fun MangaDownload.toStored() = StoredMangaDownload(
        sourceId = sourceId,
        sourceName = sourceName,
        mangaId = mangaId,
        mangaTitle = mangaTitle,
        chapterId = chapterId,
        chapterName = chapterName,
        chapterNumber = chapterNumber,
    )
}
