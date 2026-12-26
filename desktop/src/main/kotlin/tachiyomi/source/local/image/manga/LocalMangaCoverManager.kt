package tachiyomi.source.local.image.manga

import com.hippo.unifile.UniFile
import tachiyomi.source.local.io.manga.LocalMangaSourceFileSystem
import java.io.InputStream

private const val DEFAULT_COVER_NAME = "cover.jpg"

class LocalMangaCoverManager(private val fileSystem: LocalMangaSourceFileSystem) {

    fun find(mangaUrl: String): UniFile? =
        fileSystem.getFilesInMangaDirectory(mangaUrl).firstOrNull {
            it.isFile() &&
                it.nameWithoutExtension.lowercase() in COVER_NAMES &&
                it.extension?.lowercase() in IMAGE_EXTENSIONS
        }

    fun update(mangaUrl: String, inputStream: InputStream): UniFile? {
        val dir = fileSystem.getMangaDirectory(mangaUrl) ?: return null
        val target = dir.findFile(DEFAULT_COVER_NAME) ?: dir.createFile(DEFAULT_COVER_NAME) ?: return null
        inputStream.use { input ->
            target.openOutputStream().use { output -> input.copyTo(output) }
        }
        return target
    }

    companion object {
        private val COVER_NAMES = setOf("cover", "poster", "folder", "thumb")
        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
    }
}
