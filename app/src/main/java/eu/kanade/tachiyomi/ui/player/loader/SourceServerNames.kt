package eu.kanade.tachiyomi.ui.player.loader

import android.content.Context
import eu.kanade.tachiyomi.animesource.model.Hoster
import kotlinx.serialization.json.Json
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.File

/**
 * Names of the servers each source has offered, for the per-extension hoster priority. Unlike the
 * [HosterCache], which only holds links while they're valid (and nothing when it's turned off),
 * the names are kept until the source's settings are cleared.
 */
class SourceServerNames(private val file: File) {

    private val json = Json { ignoreUnknownKeys = true }
    private var namesBySource: MutableMap<Long, List<String>>? = null

    /** Writes to disk when new names show up, so call it off the main thread. */
    fun record(sourceId: Long, hosters: List<Hoster>) = synchronized(this) {
        val names = loaded()
        val known = names[sourceId].orEmpty()
        val added = hosters.serverNames().filter { name -> known.none { it.equals(name, ignoreCase = true) } }
        if (added.isEmpty()) return
        names[sourceId] = (known + added).takeLast(MAX_NAMES_PER_SOURCE)
        write(names)
    }

    fun names(sourceId: Long): List<String> = synchronized(this) { loaded()[sourceId].orEmpty() }

    fun snapshot(): Map<Long, List<String>> = synchronized(this) { loaded().toMap() }

    fun clearSource(sourceId: Long) = synchronized(this) {
        val names = loaded()
        if (names.remove(sourceId) != null) write(names)
    }

    private fun loaded(): MutableMap<Long, List<String>> = namesBySource ?: read().also { namesBySource = it }

    private fun read(): MutableMap<Long, List<String>> {
        if (!file.exists()) return mutableMapOf()
        return try {
            json.decodeFromString<Map<Long, List<String>>>(file.readText()).toMutableMap()
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Discarding unreadable server names" }
            mutableMapOf()
        }
    }

    private fun write(names: Map<Long, List<String>>) {
        val tmpFile = File(file.parentFile, "${file.name}.tmp")
        tmpFile.writeText(json.encodeToString(names))
        tmpFile.renameTo(file)
    }

    companion object {
        private const val MAX_NAMES_PER_SOURCE = 50

        @Volatile
        private var sharedInstance: SourceServerNames? = null

        fun shared(context: Context): SourceServerNames =
            sharedInstance ?: synchronized(this) {
                sharedInstance
                    ?: SourceServerNames(File(context.applicationContext.filesDir, "source_server_names.json"))
                        .also { sharedInstance = it }
            }
    }
}

/** Hoster names, or the servers in the video titles for extensions without hosters. */
fun List<Hoster>.serverNames(): List<String> =
    flatMap { hoster ->
        if (hoster.hosterName == Hoster.NO_HOSTER_LIST) {
            hoster.videoList.orEmpty().map { HosterPriority.serverName(it.videoTitle) }
        } else {
            listOf(hoster.hosterName)
        }
    }.distinctBy { it.lowercase() }
