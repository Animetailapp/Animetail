package mihon.data.cache

import com.animetail.desktop.core.AppPaths
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/**
 * Disk cache for chapter page lists and downloaded online images on desktop JVM.
 */
class ChapterCache(
    baseDir: File = File(AppPaths.defaultRootDir(), "cache/chapters"),
) {
    private val pagesDir = File(baseDir, "pages").apply { mkdirs() }
    private val imagesDir = File(baseDir, "images").apply { mkdirs() }

    fun getPageListJson(key: String): String? {
        val file = File(pagesDir, "${hash(key)}.json")
        return if (file.isFile) runCatching { file.readText() }.getOrNull() else null
    }

    fun putPageListJson(key: String, jsonText: String) {
        File(pagesDir, "${hash(key)}.json").writeText(jsonText)
    }

    fun getImageFile(imageUrl: String): File = File(imagesDir, hash(imageUrl))

    fun isImageInCache(imageUrl: String): Boolean = getImageFile(imageUrl).isFile

    fun openImage(imageUrl: String): InputStream? {
        val file = getImageFile(imageUrl)
        return if (file.isFile) file.inputStream() else null
    }

    fun putImage(imageUrl: String, input: InputStream): File {
        val target = getImageFile(imageUrl)
        input.use { src -> target.outputStream().use { dst -> src.copyTo(dst) } }
        return target
    }

    fun removeImage(imageUrl: String): Boolean = getImageFile(imageUrl).delete()

    fun totalSizeBytes(): Long =
        (pagesDir.listFiles().orEmpty().toList() + imagesDir.listFiles().orEmpty().toList())
            .filter { it.isFile }
            .sumOf { it.length() }

    fun clear(): Int {
        val all = (pagesDir.listFiles().orEmpty().toList() + imagesDir.listFiles().orEmpty().toList())
            .filter { it.isFile }
        all.forEach { it.delete() }
        return all.size
    }

    private fun hash(value: String): String = MessageDigest.getInstance("MD5")
        .digest(value.toByteArray())
        .joinToString("") { "%02x".format(it) }
}
