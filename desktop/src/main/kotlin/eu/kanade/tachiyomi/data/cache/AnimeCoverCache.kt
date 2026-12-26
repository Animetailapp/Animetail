package eu.kanade.tachiyomi.data.cache

import com.animetail.desktop.core.AppPaths
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

class AnimeCoverCache(
    baseDir: File = File(AppPaths.defaultRootDir(), "cache/images/anime_covers"),
) {
    private val cacheDir = baseDir.apply { mkdirs() }
    private val customDir = File(cacheDir, "custom").apply { mkdirs() }

    fun getCoverFile(url: String): File = File(cacheDir, keyOf(url))

    fun getCustomCoverFile(animeId: Long): File = File(customDir, "anime_$animeId.img")

    fun setCustomCoverToCache(animeId: Long, input: InputStream): File {
        val target = getCustomCoverFile(animeId)
        input.use { src -> target.outputStream().use { dst -> src.copyTo(dst) } }
        return target
    }

    fun deleteFromCache(url: String, deleteCustom: Boolean = false, animeId: Long? = null): Boolean {
        val deleted = getCoverFile(url).delete()
        val deletedCustom = if (deleteCustom && animeId != null) getCustomCoverFile(animeId).delete() else false
        return deleted || deletedCustom
    }

    fun deleteCustomCover(animeId: Long): Boolean = getCustomCoverFile(animeId).delete()

    fun clear(): Int {
        val files = cacheDir.listFiles().orEmpty().filter { it.isFile }
        files.forEach { it.delete() }
        return files.size
    }

    private fun keyOf(value: String): String = MessageDigest.getInstance("MD5")
        .digest(value.toByteArray())
        .joinToString("") { "%02x".format(it) }
}
