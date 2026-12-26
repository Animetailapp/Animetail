package eu.kanade.tachiyomi.data.cache

import com.animetail.desktop.core.AppPaths
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

class MangaCoverCache(
    baseDir: File = File(AppPaths.defaultRootDir(), "cache/images/manga_covers"),
) {
    private val cacheDir = baseDir.apply { mkdirs() }
    private val customDir = File(cacheDir, "custom").apply { mkdirs() }

    fun getCoverFile(url: String): File = File(cacheDir, keyOf(url))

    fun getCustomCoverFile(mangaId: Long): File = File(customDir, "manga_$mangaId.img")

    fun setCustomCoverToCache(mangaId: Long, input: InputStream): File {
        val target = getCustomCoverFile(mangaId)
        input.use { src -> target.outputStream().use { dst -> src.copyTo(dst) } }
        return target
    }

    fun deleteFromCache(url: String, deleteCustom: Boolean = false, mangaId: Long? = null): Boolean {
        val deleted = getCoverFile(url).delete()
        val deletedCustom = if (deleteCustom && mangaId != null) getCustomCoverFile(mangaId).delete() else false
        return deleted || deletedCustom
    }

    fun deleteCustomCover(mangaId: Long): Boolean = getCustomCoverFile(mangaId).delete()

    fun clear(): Int {
        val files = cacheDir.listFiles().orEmpty().filter { it.isFile }
        files.forEach { it.delete() }
        return files.size
    }

    private fun keyOf(value: String): String = MessageDigest.getInstance("MD5")
        .digest(value.toByteArray())
        .joinToString("") { "%02x".format(it) }
}
