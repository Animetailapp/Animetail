package eu.kanade.tachiyomi.data.download.manga

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Pure JVM deferred chapter deletion queue matching Android's `MangaDownloadPendingDeleter`.
 */
class MangaDownloadPendingDeleter(
    private val file: File,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {
    @Serializable
    data class PendingChapterEntry(
        val mangaId: Long,
        val chapterId: Long,
        val sourceName: String,
        val mangaTitle: String,
        val chapterName: String,
    )

    @Synchronized
    fun addChapters(entries: List<PendingChapterEntry>) {
        if (entries.isEmpty()) return
        val current = getPendingEntries().toMutableMap()
        entries.forEach { current[it.chapterId] = it }
        save(current)
    }

    @Synchronized
    fun getPendingEntries(): Map<Long, PendingChapterEntry> {
        if (!file.exists()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<Long, PendingChapterEntry>>(file.readText())
        }.getOrDefault(emptyMap())
    }

    @Synchronized
    fun consumeAll(): List<PendingChapterEntry> {
        val entries = getPendingEntries().values.toList()
        if (file.exists()) file.delete()
        return entries
    }

    private fun save(data: Map<Long, PendingChapterEntry>) {
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(json.encodeToString(data))
        }
    }
}
