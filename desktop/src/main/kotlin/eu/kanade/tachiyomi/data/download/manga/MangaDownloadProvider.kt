package eu.kanade.tachiyomi.data.download.manga

import java.io.File

/**
 * Pure JVM manga download directory and file path resolver matching Android's `MangaDownloadProvider`.
 */
class MangaDownloadProvider(private val rootDir: File) {
    fun getDownloadsDir(): File = File(rootDir, "downloads")

    fun getSourceDir(sourceName: String): File =
        File(getDownloadsDir(), sanitizeSegment(sourceName))

    fun getMangaDir(sourceName: String, mangaTitle: String): File =
        File(getSourceDir(sourceName), sanitizeSegment(mangaTitle))

    fun getChapterDir(sourceName: String, mangaTitle: String, chapterName: String): File =
        File(getMangaDir(sourceName, mangaTitle), sanitizeSegment(chapterName))

    fun findChapterDir(sourceName: String, mangaTitle: String, chapterName: String): File? =
        getChapterDir(sourceName, mangaTitle, chapterName).takeIf { it.exists() }

    fun getChapterCbzFile(sourceName: String, mangaTitle: String, chapterName: String): File =
        File(getMangaDir(sourceName, mangaTitle), "${sanitizeSegment(chapterName)}.cbz")

    companion object {
        private val INVALID_CHARS = Regex("""[\\/:*?"<>|]""")

        fun sanitizeSegment(raw: String): String =
            raw.replace(INVALID_CHARS, "").replace(Regex("""\s+"""), " ").trim().trimEnd('.', ' ')
                .ifEmpty { "untitled" }
    }
}
