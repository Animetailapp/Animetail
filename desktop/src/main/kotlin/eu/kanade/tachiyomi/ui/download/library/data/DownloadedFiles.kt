package eu.kanade.tachiyomi.ui.download.library.data

import eu.kanade.tachiyomi.ui.download.library.model.DownloadedFile
import java.io.File

/**
 * Pure JVM filesystem metadata scanner for downloaded episode/chapter files.
 */
object DownloadedFiles {
    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "avif", "bmp")

    fun describe(file: File, anime: Boolean): DownloadedFile? {
        if (!file.exists()) return null
        val bytes = if (file.isDirectory) {
            file.walkTopDown().filter(File::isFile).sumOf(File::length)
        } else {
            file.length()
        }
        val pageCount = if (!anime && file.isDirectory) {
            file.listFiles()?.count { f -> f.isFile && f.extension.lowercase() in IMAGE_EXTENSIONS }
        } else {
            null
        }
        return DownloadedFile(
            filePath = file.absolutePath,
            fileName = file.name,
            bytes = bytes,
            modifiedAt = file.lastModified(),
            pageCount = pageCount,
        )
    }
}
