package eu.kanade.tachiyomi.ui.player.utils

import android.content.Context
import kotlinx.serialization.json.Json
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.File

/**
 * Remembers whether the last video played for an anime, and for its source, was vertical. The video size
 * is only known after mpv opens the file, so this lets the player pick the right orientation at start
 * instead of opening in landscape and rotating afterwards. Only the most recent entries are kept.
 */
class VerticalVideoMemory(
    private val file: File,
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var entries: LinkedHashMap<String, Boolean>? = null

    fun ofAnime(animeId: Long): Boolean? = synchronized(this) { loadedEntries()[animeKey(animeId)] }

    fun ofSource(sourceId: Long): Boolean? = synchronized(this) { loadedEntries()[sourceKey(sourceId)] }

    /** Records the shape of the video that just played for [animeId] and its [sourceId]. */
    fun remember(animeId: Long, sourceId: Long, vertical: Boolean) {
        synchronized(this) {
            val entries = loadedEntries()
            val changed = put(entries, animeKey(animeId), vertical) or put(entries, sourceKey(sourceId), vertical)
            if (changed) write(entries)
        }
    }

    private fun put(entries: LinkedHashMap<String, Boolean>, key: String, vertical: Boolean): Boolean {
        if (entries[key] == vertical) return false
        // Re-inserted so the most recently played ones are the last to be dropped.
        entries.remove(key)
        entries[key] = vertical
        while (entries.size > maxEntries) entries.remove(entries.keys.first())
        return true
    }

    private fun loadedEntries(): LinkedHashMap<String, Boolean> {
        entries?.let { return it }
        val read = try {
            if (file.exists()) json.decodeFromString<Map<String, Boolean>>(file.readText()) else emptyMap()
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Discarding unreadable vertical video memory" }
            emptyMap()
        }
        return LinkedHashMap(read).also { entries = it }
    }

    private fun write(entries: Map<String, Boolean>) {
        try {
            val tmpFile = File(file.parentFile, "${file.name}.tmp")
            tmpFile.writeText(json.encodeToString(entries))
            tmpFile.renameTo(file)
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Couldn't save the vertical video memory" }
        }
    }

    private fun animeKey(animeId: Long) = "anime|$animeId"

    private fun sourceKey(sourceId: Long) = "source|$sourceId"

    companion object {
        private const val DEFAULT_MAX_ENTRIES = 500

        @Volatile
        private var sharedInstance: VerticalVideoMemory? = null

        fun shared(context: Context): VerticalVideoMemory {
            return sharedInstance ?: synchronized(this) {
                sharedInstance ?: VerticalVideoMemory(
                    File(context.applicationContext.filesDir, "vertical_videos.json"),
                ).also { sharedInstance = it }
            }
        }
    }
}
