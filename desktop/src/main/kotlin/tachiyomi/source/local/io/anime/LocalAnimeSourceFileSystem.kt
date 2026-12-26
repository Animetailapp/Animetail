package tachiyomi.source.local.io.anime

import com.hippo.unifile.UniFile
import java.io.File

class LocalAnimeSourceFileSystem(private val baseDirProvider: () -> File) {

    fun getBaseDirectory(): UniFile? =
        baseDirProvider().takeIf { it.exists() || it.mkdirs() }?.let { UniFile.fromFile(it) }

    fun getFilesInBaseDirectory(): List<UniFile> =
        getBaseDirectory()?.listFiles().orEmpty().toList()

    fun getAnimeDirectory(name: String): UniFile? {
        val candidate = File(name)
        if (candidate.isAbsolute && candidate.exists()) return UniFile.fromFile(candidate)
        return getBaseDirectory()?.findFile(name)
    }

    fun getFilesInAnimeDirectory(name: String): List<UniFile> =
        getAnimeDirectory(name)?.listFiles().orEmpty().toList()
}
