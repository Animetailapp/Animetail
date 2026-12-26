package tachiyomi.source.local.image.anime

import com.hippo.unifile.UniFile
import tachiyomi.source.local.io.anime.LocalAnimeSourceFileSystem
import java.io.InputStream

private const val DEFAULT_BACKGROUND_NAME = "background.jpg"

class LocalAnimeBackgroundManager(private val fileSystem: LocalAnimeSourceFileSystem) {

    fun find(animeUrl: String): UniFile? =
        fileSystem.getFilesInAnimeDirectory(animeUrl).firstOrNull {
            it.isFile() &&
                it.nameWithoutExtension.equals("background", ignoreCase = true) &&
                it.extension?.lowercase() in IMAGE_EXTENSIONS
        }

    fun update(animeUrl: String, inputStream: InputStream): UniFile? {
        val dir = fileSystem.getAnimeDirectory(animeUrl) ?: return null
        val target = dir.findFile(DEFAULT_BACKGROUND_NAME) ?: dir.createFile(DEFAULT_BACKGROUND_NAME) ?: return null
        inputStream.use { input ->
            target.openOutputStream().use { output -> input.copyTo(output) }
        }
        return target
    }

    companion object {
        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
    }
}
