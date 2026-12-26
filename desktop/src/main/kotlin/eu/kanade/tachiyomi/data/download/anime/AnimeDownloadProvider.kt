package eu.kanade.tachiyomi.data.download.anime

import java.io.File

/**
 * Pure JVM anime download directory and file path resolver matching Android's `AnimeDownloadProvider`.
 */
class AnimeDownloadProvider(private val rootDir: File) {
    fun getDownloadsDir(): File = File(rootDir, "downloads")

    fun getSourceDir(sourceName: String): File =
        File(getDownloadsDir(), sanitizeSegment(sourceName))

    fun getAnimeDir(sourceName: String, animeTitle: String): File =
        File(getSourceDir(sourceName), sanitizeSegment(animeTitle))

    fun getEpisodeDir(sourceName: String, animeTitle: String, episodeName: String): File =
        File(getAnimeDir(sourceName, animeTitle), sanitizeSegment(episodeName))

    fun findEpisodeDir(sourceName: String, animeTitle: String, episodeName: String): File? =
        getEpisodeDir(sourceName, animeTitle, episodeName).takeIf { it.exists() }

    fun findEpisodeFile(sourceName: String, animeTitle: String, episodeName: String): File? {
        val dir = findEpisodeDir(sourceName, animeTitle, episodeName) ?: return null
        return dir.listFiles()
            ?.firstOrNull { it.isFile && it.extension.lowercase() in VIDEO_EXTENSIONS }
    }

    fun getValidEpisodeDirName(episodeName: String, scanlator: String? = null): String {
        val base = if (scanlator.isNullOrBlank()) episodeName else "${scanlator}_$episodeName"
        return sanitizeSegment(base)
    }

    companion object {
        val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "webm", "avi", "mov", "ts", "m4v")
        private val INVALID_CHARS = Regex("""[\\/:*?"<>|]""")

        fun sanitizeSegment(raw: String): String =
            raw.replace(INVALID_CHARS, "").replace(Regex("""\s+"""), " ").trim().trimEnd('.', ' ')
                .ifEmpty { "untitled" }
    }
}
