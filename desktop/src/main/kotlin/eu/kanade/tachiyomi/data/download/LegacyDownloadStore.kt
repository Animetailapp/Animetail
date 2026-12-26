package eu.kanade.tachiyomi.data.download

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Migrates entries from a shared legacy download queue file into separate anime/manga queue files.
 */
object LegacyDownloadStore {
    private val json = Json { ignoreUnknownKeys = true }

    fun migrateEntries(
        legacyFile: File,
        targetFile: File,
        belongsHere: (String) -> Boolean,
    ): Int {
        if (!legacyFile.exists()) return 0
        val legacyEntries = runCatching {
            json.decodeFromString<Map<String, String>>(legacyFile.readText())
        }.getOrDefault(emptyMap())
        val matched = legacyEntries.filterValues(belongsHere)
        if (matched.isEmpty()) return 0

        val existing = if (targetFile.exists()) {
            runCatching {
                json.decodeFromString<Map<String, String>>(targetFile.readText())
            }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }

        targetFile.parentFile?.mkdirs()
        targetFile.writeText(json.encodeToString(existing + matched))
        val remaining = legacyEntries - matched.keys
        if (remaining.isEmpty()) {
            legacyFile.delete()
        } else {
            legacyFile.writeText(json.encodeToString(remaining))
        }
        return matched.size
    }
}
