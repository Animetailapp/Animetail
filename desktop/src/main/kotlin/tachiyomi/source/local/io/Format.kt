package tachiyomi.source.local.io

import com.hippo.unifile.UniFile
import tachiyomi.source.local.io.ArchiveManga.isSupported as isArchiveSupported

sealed interface Format {
    data class Directory(val file: UniFile) : Format
    data class Archive(val file: UniFile) : Format
    data class Epub(val file: UniFile) : Format

    class UnknownFormatException(message: String? = null) : Exception(message)

    companion object {
        fun valueOf(file: UniFile): Format = when {
            file.isDirectory() -> Directory(file)
            file.extension.equals("epub", ignoreCase = true) -> Epub(file)
            isArchiveSupported(file) -> Archive(file)
            else -> throw UnknownFormatException("Unsupported format: ${file.name}")
        }
    }
}
