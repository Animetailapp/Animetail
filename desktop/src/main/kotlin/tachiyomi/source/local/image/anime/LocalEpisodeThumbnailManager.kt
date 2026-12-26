package tachiyomi.source.local.image.anime

import com.hippo.unifile.UniFile
import tachiyomi.source.local.io.anime.LocalAnimeSourceFileSystem

class LocalEpisodeThumbnailManager(private val fileSystem: LocalAnimeSourceFileSystem) {

    fun find(animeUrl: String, episodeName: String): UniFile? {
        val base = episodeName.substringBeforeLast('.')
        return fileSystem.getFilesInAnimeDirectory(animeUrl).firstOrNull {
            it.isFile() &&
                it.nameWithoutExtension.equals(base, ignoreCase = true) &&
                it.extension?.lowercase() in IMAGE_EXTENSIONS
        }
    }

    companion object {
        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
    }
}
