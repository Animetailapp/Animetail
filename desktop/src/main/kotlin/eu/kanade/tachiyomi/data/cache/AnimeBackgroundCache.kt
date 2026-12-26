package eu.kanade.tachiyomi.data.cache

import com.animetail.desktop.core.AppPaths
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

class AnimeBackgroundCache(
    baseDir: File = File(AppPaths.defaultRootDir(), "cache/images/backgrounds"),
) {
    private val cacheDir = baseDir.apply { mkdirs() }
    private val customDir = File(cacheDir, "custom").apply { mkdirs() }

    fun getBackgroundFile(url: String): File = File(cacheDir, keyOf(url))

    fun getCustomBackgroundFile(animeId: Long): File = File(customDir, "anime_$animeId.img")

    fun setCustomBackgroundToCache(animeId: Long, input: InputStream): File {
        val target = getCustomBackgroundFile(animeId)
        input.use { src -> target.outputStream().use { dst -> src.copyTo(dst) } }
        return target
    }

    fun deleteFromCache(url: String, deleteCustom: Boolean = false, animeId: Long? = null): Boolean {
        val deleted = getBackgroundFile(url).delete()
        val deletedCustom = if (deleteCustom && animeId != null) getCustomBackgroundFile(animeId).delete() else false
        return deleted || deletedCustom
    }

    fun deleteCustomBackground(animeId: Long): Boolean = getCustomBackgroundFile(animeId).delete()

    fun clear(): Int {
        val files = cacheDir.listFiles().orEmpty().filter { it.isFile }
        files.forEach { it.delete() }
        return files.size
    }

    private fun keyOf(value: String): String = MessageDigest.getInstance("MD5")
        .digest(value.toByteArray())
        .joinToString("") { "%02x".format(it) }
}
