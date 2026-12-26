package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.ui.player.utils.RememberedTrack
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/** The subtitle and audio tracks last picked in a source. */
@Serializable
data class RememberedTracks(
    val subtitle: RememberedTrack? = null,
    val audio: RememberedTrack? = null,
)

/**
 * 1:1 desktop port of Android's `RememberedTracksStore`.
 */
class RememberedTracksStore(private val file: File) {
    private val json = Json { ignoreUnknownKeys = true }
    private var entries: MutableMap<Long, RememberedTracks>? = null

    fun get(sourceId: Long): RememberedTracks = synchronized(this) {
        loadedEntries()[sourceId] ?: RememberedTracks()
    }

    fun update(sourceId: Long, change: (RememberedTracks) -> RememberedTracks) {
        synchronized(this) {
            val map = loadedEntries()
            val current = map[sourceId] ?: RememberedTracks()
            val updated = change(current)
            if (updated == current) return
            map[sourceId] = updated
            write(map)
        }
    }

    private fun loadedEntries(): MutableMap<Long, RememberedTracks> {
        entries?.let { return it }
        val read = if (file.exists()) {
            runCatching {
                json.decodeFromString<Map<Long, RememberedTracks>>(file.readText())
            }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }
        return read.toMutableMap().also { entries = it }
    }

    private fun write(data: Map<Long, RememberedTracks>) {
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
}
