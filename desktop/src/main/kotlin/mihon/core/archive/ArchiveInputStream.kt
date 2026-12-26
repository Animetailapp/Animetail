package mihon.core.archive

import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Pure-JVM port of Android's `mihon.core.archive.ArchiveInputStream` backed by `java.util.zip.ZipInputStream`.
 */
internal class ArchiveInputStream(rawStream: InputStream) : InputStream() {
    private val zis = ZipInputStream(rawStream.buffered())

    override fun read(): Int = zis.read()

    override fun read(b: ByteArray, off: Int, len: Int): Int = zis.read(b, off, len)

    fun getNextEntry(): ArchiveEntry? {
        val entry = zis.nextEntry ?: return null
        return ArchiveEntry(
            name = entry.name,
            isFile = !entry.isDirectory,
            size = entry.size,
        )
    }

    override fun close() {
        zis.close()
    }
}
