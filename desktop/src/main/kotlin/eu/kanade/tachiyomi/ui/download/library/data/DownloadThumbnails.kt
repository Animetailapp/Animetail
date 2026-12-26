package eu.kanade.tachiyomi.ui.download.library.data

import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Pure JVM thumbnail path cache for downloaded episodes/chapters matching Android's `DownloadThumbnails`.
 */
class DownloadThumbnails(private val cacheDir: File) {
    private val memoryCache = ConcurrentHashMap<String, String>()

    fun getCached(filePath: String): String? {
        memoryCache[filePath]?.let { path ->
            if (File(path).exists()) return path
            memoryCache.remove(filePath)
        }
        val candidate = thumbnailFileFor(filePath)
        return if (candidate.exists()) {
            candidate.absolutePath.also { memoryCache[filePath] = it }
        } else {
            null
        }
    }

    fun store(filePath: String, bytes: ByteArray): String? = runCatching {
        cacheDir.mkdirs()
        val target = thumbnailFileFor(filePath)
        target.writeBytes(bytes)
        target.absolutePath.also { memoryCache[filePath] = it }
    }.getOrNull()

    fun clear() {
        memoryCache.clear()
        if (cacheDir.exists()) {
            cacheDir.listFiles()?.forEach { it.delete() }
        }
    }

    private fun thumbnailFileFor(filePath: String): File {
        val hash = filePath.hashCode().toUInt().toString(16)
        return File(cacheDir, "$hash.jpg")
    }
}
