package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Hoster
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * 1:1 desktop port of Android's `SourceServerNames`.
 */
class SourceServerNames(private val file: File) {
    private val json = Json { ignoreUnknownKeys = true }
    private var namesBySource: MutableMap<Long, List<String>>? = null

    fun record(sourceId: Long, hosters: List<Hoster>) = synchronized(this) {
        val names = loaded()
        val known = names[sourceId].orEmpty()
        val added = hosters.serverNames().filter { name -> known.none { it.equals(name, ignoreCase = true) } }
        if (added.isEmpty()) return
        names[sourceId] = (known + added).takeLast(MAX_NAMES_PER_SOURCE)
        write(names)
    }

    fun names(sourceId: Long): List<String> = synchronized(this) { loaded()[sourceId].orEmpty() }

    fun clearSource(sourceId: Long) = synchronized(this) {
        val names = loaded()
        if (names.remove(sourceId) != null) write(names)
    }

    private fun loaded(): MutableMap<Long, List<String>> = namesBySource ?: read().also { namesBySource = it }

    private fun read(): MutableMap<Long, List<String>> {
        if (!file.exists()) return mutableMapOf()
        return runCatching {
            json.decodeFromString<Map<Long, List<String>>>(file.readText()).toMutableMap()
        }.getOrDefault(mutableMapOf())
    }

    private fun write(names: Map<Long, List<String>>) {
        runCatching {
            file.parentFile?.mkdirs()
            val tmpFile = File(file.parentFile, "${file.name}.tmp")
            tmpFile.writeText(json.encodeToString(names))
            if (!tmpFile.renameTo(file)) {
                file.writeText(json.encodeToString(names))
                tmpFile.delete()
            }
        }
    }

    companion object {
        private const val MAX_NAMES_PER_SOURCE = 50
    }
}

/** Hoster names, or the video titles for extensions without hosters. */
fun List<Hoster>.serverNames(): List<String> =
    flatMap { hoster ->
        if (hoster.hosterName == Hoster.NO_HOSTER_LIST) {
            hoster.videoList.orEmpty().map { it.videoTitle.substringBefore(" - ").trim() }
        } else {
            listOf(hoster.hosterName)
        }
    }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
