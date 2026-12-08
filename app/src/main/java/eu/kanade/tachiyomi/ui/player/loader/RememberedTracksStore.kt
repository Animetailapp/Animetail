package eu.kanade.tachiyomi.ui.player.loader

import android.content.Context
import eu.kanade.tachiyomi.ui.player.utils.RememberedTrack
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.File

/** The subtitle and audio tracks last picked in a source. */
@Serializable
data class RememberedTracks(
    val subtitle: RememberedTrack? = null,
    val audio: RememberedTrack? = null,
)

/**
 * Keeps the subtitle and audio tracks the user last picked in each source, so other videos and
 * other anime of the same extension start with them when they offer them.
 */
class RememberedTracksStore(private val file: File) {

    private val json = Json { ignoreUnknownKeys = true }
    private var entries: MutableMap<Long, RememberedTracks>? = null

    fun get(sourceId: Long): RememberedTracks = synchronized(this) {
        loadedEntries()[sourceId] ?: RememberedTracks()
    }

    /** Writes to disk when the choice changed, so call it off the main thread. */
    fun update(sourceId: Long, change: (RememberedTracks) -> RememberedTracks) {
        synchronized(this) {
            val entries = loadedEntries()
            val current = entries[sourceId] ?: RememberedTracks()
            val updated = change(current)
            if (updated == current) return
            entries[sourceId] = updated
            write(entries)
        }
    }

    private fun loadedEntries(): MutableMap<Long, RememberedTracks> {
        entries?.let { return it }
        val read = try {
            if (file.exists()) json.decodeFromString<Map<Long, RememberedTracks>>(file.readText()) else emptyMap()
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Discarding unreadable remembered tracks" }
            emptyMap()
        }
        return read.toMutableMap().also { entries = it }
    }

    private fun write(entries: Map<Long, RememberedTracks>) {
        try {
            val tmpFile = File(file.parentFile, "${file.name}.tmp")
            tmpFile.writeText(json.encodeToString(entries))
            tmpFile.renameTo(file)
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Couldn't save the remembered tracks" }
        }
    }

    companion object {
        @Volatile
        private var sharedInstance: RememberedTracksStore? = null

        fun shared(context: Context): RememberedTracksStore {
            return sharedInstance ?: synchronized(this) {
                sharedInstance ?: RememberedTracksStore(
                    File(context.applicationContext.filesDir, "remembered_tracks.json"),
                ).also { sharedInstance = it }
            }
        }
    }
}
