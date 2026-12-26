package eu.kanade.tachiyomi.ui.player.loader

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/** Hoster and video that last played for an episode, matched by name since indices change. */
@Serializable
data class LastPlayedVideo(val hosterName: String, val videoTitle: String)

/**
 * 1:1 desktop port of Android's `LastPlayedVideoStore`.
 */
class LastPlayedVideoStore(
    private val file: File,
    private val maxEpisodes: Int = DEFAULT_MAX_EPISODES,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var entries: LinkedHashMap<String, LastPlayedVideo>? = null

    fun get(sourceId: Long, episodeUrl: String): LastPlayedVideo? = synchronized(this) {
        loadedEntries()[key(sourceId, episodeUrl)]
    }

    fun put(sourceId: Long, episodeUrl: String, video: LastPlayedVideo) {
        synchronized(this) {
            val map = loadedEntries()
            val entryKey = key(sourceId, episodeUrl)
            if (map[entryKey] == video) return
            map.remove(entryKey)
            map[entryKey] = video
            while (map.size > maxEpisodes) {
                map.remove(map.keys.first())
            }
            write(map)
        }
    }

    private fun loadedEntries(): LinkedHashMap<String, LastPlayedVideo> {
        entries?.let { return it }
        val read = if (file.exists()) {
            runCatching {
                json.decodeFromString<Map<String, LastPlayedVideo>>(file.readText())
            }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }
        return LinkedHashMap(read).also { entries = it }
    }

    private fun write(data: Map<String, LastPlayedVideo>) {
        runCatching {
            file.parentFile?.mkdirs()
            val tmpFile = File(file.parentFile, "${file.name}.tmp")
            tmpFile.writeText(json.encodeToString(data))
            if (!tmpFile.renameTo(file)) {
                file.writeText(json.encodeToString(data))
                tmpFile.delete()
            }
        }
    }

    private fun key(sourceId: Long, episodeUrl: String) = "$sourceId|$episodeUrl"

    companion object {
        private const val DEFAULT_MAX_EPISODES = 500
    }
}
