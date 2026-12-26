package mihon.core.archive

import java.io.Closeable
import java.io.File
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Pure JVM port of Android's `mihon.core.archive.ZipWriter` writing uncompressed (`STORED`) CBZ/ZIP entries.
 */
class ZipWriter(targetFile: File) : Closeable {
    private val zos: ZipOutputStream = ZipOutputStream(targetFile.outputStream().buffered())

    fun write(file: File, entryName: String = file.name) {
        val bytes = file.readBytes()
        val crc = CRC32().apply { update(bytes) }
        val entry = ZipEntry(entryName).apply {
            method = ZipEntry.STORED
            size = bytes.size.toLong()
            compressedSize = bytes.size.toLong()
            this.crc = crc.value
            time = file.lastModified()
        }
        zos.putNextEntry(entry)
        zos.write(bytes)
        zos.closeEntry()
    }

    override fun close() {
        zos.close()
    }
}
