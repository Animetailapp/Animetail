package eu.kanade.tachiyomi.ui.player.loader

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
        if (file.exists()) file.delete()
    }
}
