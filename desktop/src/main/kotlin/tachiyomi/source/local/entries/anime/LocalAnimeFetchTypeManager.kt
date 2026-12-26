package tachiyomi.source.local.entries.anime

import eu.kanade.tachiyomi.animesource.model.FetchType
import java.io.File
import java.util.Locale

/**
 * Pure JVM port of Android's `tachiyomi.source.local.entries.anime.LocalAnimeFetchTypeManager`.
 */
class LocalAnimeFetchTypeManager {
    fun find(animeDir: File): FetchType {
        val files = animeDir.listFiles().orEmpty()
        return when {
            files.any { it.isFile && it.extension.lowercase(Locale.ROOT) in VIDEO_EXTENSIONS } -> FetchType.Episodes
            files.any { it.isDirectory && !it.name.startsWith('.') } -> FetchType.Seasons
            else -> FetchType.Episodes
        }
    }

    fun find(animeUrl: String): FetchType = find(File(animeUrl))

    companion object {
        private val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "avi", "webm", "mov", "m4v", "wmv", "ts", "flv")
    }
}
