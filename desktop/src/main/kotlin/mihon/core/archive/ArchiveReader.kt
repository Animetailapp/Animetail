package mihon.core.archive

import java.io.Closeable
import java.io.File
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

data class ArchiveEntry(
    val name: String,
    val isFile: Boolean,
    val size: Long = -1L,
)

/**
 * Pure JVM port of Android's `mihon.core.archive.ArchiveReader` backed by `java.util.zip.ZipFile`.
 * Preserves the `useEntries` / `getInputStream` / `Closeable` contract.
 */
class ArchiveReader(private val file: File) : Closeable {
    private val zipFile: ZipFile = ZipFile(file)

    fun <T> useEntries(block: (Sequence<ArchiveEntry>) -> T): T {
        val entries = zipFile.entries().asSequence().map { entry: ZipEntry ->
            ArchiveEntry(
                name = entry.name,
                isFile = !entry.isDirectory,
                size = entry.size,
            )
        }
        return block(entries)
    }

    fun getInputStream(entryName: String): InputStream? {
        val entry = zipFile.getEntry(entryName) ?: return null
        return zipFile.getInputStream(entry)
    }

    override fun close() {
        zipFile.close()
    }
}
