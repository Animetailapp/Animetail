package tachiyomi.source.local.io.manga

import com.hippo.unifile.UniFile
import java.io.File

class LocalMangaSourceFileSystem(private val baseDirProvider: () -> File) {

    fun getBaseDirectory(): UniFile? =
        baseDirProvider().takeIf { it.exists() || it.mkdirs() }?.let { UniFile.fromFile(it) }

    fun getFilesInBaseDirectory(): List<UniFile> =
        getBaseDirectory()?.listFiles().orEmpty().toList()

    fun getMangaDirectory(name: String): UniFile? {
        val candidate = File(name)
        if (candidate.isAbsolute && candidate.exists()) return UniFile.fromFile(candidate)
        return getBaseDirectory()?.findFile(name)
    }

    fun getFilesInMangaDirectory(name: String): List<UniFile> =
        getMangaDirectory(name)?.listFiles().orEmpty().toList()
}
