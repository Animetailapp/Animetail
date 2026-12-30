package com.animetail.desktop.extensions

import com.github.junrar.Archive
import com.github.junrar.exception.UnsupportedRarV5Exception
import com.hippo.unifile.UniFile
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.CompressorStreamFactory
import tachiyomi.core.metadata.comicinfo.COMIC_INFO_FILE
import tachiyomi.source.local.io.ArchiveManga
import tachiyomi.source.local.io.Format
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.util.Locale
import java.util.zip.ZipFile

class UnsupportedArchiveException(message: String, cause: Throwable? = null) : IOException(message, cause)

/**
 * Pure-JVM reader for local manga archives (`.cbz`, `.zip`, `.epub`, `.cbr`, `.rar`, `.7z`, `.cb7`, `.tar`, `.cbt`).
 *
 * Uses:
 * - `java.util.zip.ZipFile` for ZIP / CBZ / EPUB
 * - `org.apache.commons.compress.archivers.sevenz.SevenZFile` (+ `org.tukaani:xz`) for 7Z / CB7
 * - `org.apache.commons.compress.archivers.tar.TarArchiveInputStream` for TAR / CBT (plain or compressed)
 * - `com.github.junrar.Archive` for RAR v1-v4 / CBR (surfaces [UnsupportedArchiveException] on RAR5 / corrupt headers)
 */
object LocalMangaArchiveReader {

    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
    private val COVER_NAMES = setOf("cover", "poster", "folder", "thumb")

    private val ZIP_MAGIC = byteArrayOf(0x50, 0x4B, 0x03, 0x04)
    private val SEVEN_Z_MAGIC = byteArrayOf(0x37, 0x7A, 0xBC.toByte(), 0xAF.toByte(), 0x27, 0x1C)
    private val RAR4_MAGIC = byteArrayOf(0x52, 0x61, 0x72, 0x21, 0x1A, 0x07, 0x00)
    private val RAR5_MAGIC = byteArrayOf(0x52, 0x61, 0x72, 0x21, 0x1A, 0x07, 0x01, 0x00)

    private enum class ArchiveKind {
        ZIP,
        SEVEN_Z,
        TAR,
        RAR,
    }

    fun isSupportedArchive(file: File): Boolean {
        if (!file.isFile) return false
        val uniFile = UniFile(file)
        return ArchiveManga.isSupported(uniFile) || runCatching {
            Format.valueOf(uniFile) is Format.Epub
        }.getOrDefault(false)
    }

    fun isRar5(file: File): Boolean {
        val header = readHeaderBytes(file, RAR5_MAGIC.size)
        return startsWith(header, RAR5_MAGIC)
    }

    fun listEntries(file: File): List<String> {
        if (!file.isFile) return emptyList()
        return when (detectKind(file)) {
            ArchiveKind.ZIP -> listZipEntries(file)
            ArchiveKind.SEVEN_Z -> listSevenZEntries(file)
            ArchiveKind.TAR -> listTarEntries(file)
            ArchiveKind.RAR -> listRarEntries(file)
            null -> emptyList()
        }
    }

    fun listImageEntries(file: File, naturalComparator: Comparator<String>): List<String> =
        listEntries(file)
            .filter(::isImageEntry)
            .sortedWith(naturalComparator)

    fun readEntryBytes(file: File, entryName: String): ByteArray? {
        if (!file.isFile) return null
        val normalizedTarget = normalizeEntryName(entryName)
        return when (detectKind(file)) {
            ArchiveKind.ZIP -> readZipEntry(file, normalizedTarget)
            ArchiveKind.SEVEN_Z -> readSevenZEntry(file, normalizedTarget)
            ArchiveKind.TAR -> readTarEntry(file, normalizedTarget)
            ArchiveKind.RAR -> readRarEntry(file, normalizedTarget)
            null -> null
        }
    }

    fun openEntryStream(file: File, entryName: String): InputStream? =
        readEntryBytes(file, entryName)?.let(::ByteArrayInputStream)

    fun readComicInfoXml(file: File): ByteArray? {
        val entry = runCatching { listEntries(file) }
            .getOrDefault(emptyList())
            .firstOrNull { it.substringAfterLast('/').equals(COMIC_INFO_FILE, ignoreCase = true) }
            ?: return null
        return runCatching { readEntryBytes(file, entry) }.getOrNull()
    }

    fun extractCoverImage(
        file: File,
        naturalComparator: Comparator<String>,
    ): Pair<String, ByteArray>? {
        val images = runCatching { listImageEntries(file, naturalComparator) }.getOrDefault(emptyList())
        if (images.isEmpty()) return null
        val chosen = images.firstOrNull { entry ->
            val baseName = entry.substringAfterLast('/').substringBeforeLast('.').lowercase(Locale.ROOT)
            baseName in COVER_NAMES
        } ?: images.first()
        val bytes = runCatching { readEntryBytes(file, chosen) }.getOrNull() ?: return null
        return chosen to bytes
    }

    private fun detectKind(file: File): ArchiveKind? {
        val header = readHeaderBytes(file, 8)
        if (startsWith(header, ZIP_MAGIC)) return ArchiveKind.ZIP
        if (startsWith(header, SEVEN_Z_MAGIC)) return ArchiveKind.SEVEN_Z
        if (startsWith(header, RAR5_MAGIC) || startsWith(header, RAR4_MAGIC)) return ArchiveKind.RAR

        return when (file.extension.lowercase(Locale.ROOT)) {
            "zip", "cbz", "epub" -> ArchiveKind.ZIP
            "7z", "cb7" -> ArchiveKind.SEVEN_Z
            "tar", "cbt" -> ArchiveKind.TAR
            "rar", "cbr" -> ArchiveKind.RAR
            else -> null
        }
    }

    private fun listZipEntries(file: File): List<String> = ZipFile(file).use { zip ->
        zip.entries().asSequence()
            .filter { !it.isDirectory }
            .map { normalizeEntryName(it.name) }
            .filter { !isIgnoredEntry(it) }
            .toList()
    }

    private fun readZipEntry(file: File, normalizedTarget: String): ByteArray? = ZipFile(file).use { zip ->
        val direct = zip.getEntry(normalizedTarget)
            ?: zip.entries().asSequence().firstOrNull {
                !it.isDirectory &&
                    normalizeEntryName(it.name) == normalizedTarget
            }
            ?: return@use null
        zip.getInputStream(direct).use { it.readBytes() }
    }

    private fun listSevenZEntries(file: File): List<String> =
        SevenZFile.builder().setFile(file).get().use { sevenZ ->
            val result = mutableListOf<String>()
            var entry = sevenZ.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val name = normalizeEntryName(entry.name.orEmpty())
                    if (!isIgnoredEntry(name)) result.add(name)
                }
                entry = sevenZ.nextEntry
            }
            result
        }

    private fun readSevenZEntry(file: File, normalizedTarget: String): ByteArray? =
        SevenZFile.builder().setFile(file).get().use { sevenZ ->
            var entry = sevenZ.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && normalizeEntryName(entry.name.orEmpty()) == normalizedTarget) {
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    while (true) {
                        val read = sevenZ.read(buf)
                        if (read <= 0) break
                        out.write(buf, 0, read)
                    }
                    return@use out.toByteArray()
                }
                entry = sevenZ.nextEntry
            }
            null
        }

    private fun openTarStream(file: File): TarArchiveInputStream {
        val buffered = BufferedInputStream(FileInputStream(file))
        val unwrapped: InputStream = runCatching {
            CompressorStreamFactory().createCompressorInputStream(buffered)
        }.getOrElse {
            buffered
        }
        return TarArchiveInputStream(unwrapped)
    }

    private fun listTarEntries(file: File): List<String> = openTarStream(file).use { tar ->
        val result = mutableListOf<String>()
        var entry = tar.nextEntry
        while (entry != null) {
            if (!entry.isDirectory) {
                val name = normalizeEntryName(entry.name.orEmpty())
                if (!isIgnoredEntry(name)) result.add(name)
            }
            entry = tar.nextEntry
        }
        result
    }

    private fun readTarEntry(file: File, normalizedTarget: String): ByteArray? = openTarStream(file).use { tar ->
        var entry = tar.nextEntry
        while (entry != null) {
            if (!entry.isDirectory && normalizeEntryName(entry.name.orEmpty()) == normalizedTarget) {
                return@use tar.readBytes()
            }
            entry = tar.nextEntry
        }
        null
    }

    private fun listRarEntries(file: File): List<String> {
        if (isRar5(file)) {
            throw UnsupportedArchiveException(
                "RAR5 archives are not supported by pure-JVM junrar (${file.name}); repackage as CBZ/7z/RAR4.",
            )
        }
        return try {
            Archive(file).use { rar ->
                rar.fileHeaders
                    .filter { !it.isDirectory }
                    .map { normalizeEntryName(it.fileName.orEmpty()) }
                    .filter { !isIgnoredEntry(it) }
            }
        } catch (e: UnsupportedRarV5Exception) {
            throw UnsupportedArchiveException(
                "RAR5 archives are not supported by pure-JVM junrar (${file.name}); repackage as CBZ/7z/RAR4.",
                e,
            )
        } catch (e: Exception) {
            throw UnsupportedArchiveException("Unable to read RAR archive ${file.name}: ${e.message}", e)
        }
    }

    private fun readRarEntry(file: File, normalizedTarget: String): ByteArray? {
        if (isRar5(file)) {
            throw UnsupportedArchiveException(
                "RAR5 archives are not supported by pure-JVM junrar (${file.name}); repackage as CBZ/7z/RAR4.",
            )
        }
        return try {
            Archive(file).use { rar ->
                val header = rar.fileHeaders.firstOrNull {
                    !it.isDirectory && normalizeEntryName(it.fileName.orEmpty()) == normalizedTarget
                } ?: return@use null
                val out = ByteArrayOutputStream()
                rar.extractFile(header, out)
                out.toByteArray()
            }
        } catch (e: UnsupportedRarV5Exception) {
            throw UnsupportedArchiveException(
                "RAR5 archives are not supported by pure-JVM junrar (${file.name}); repackage as CBZ/7z/RAR4.",
                e,
            )
        } catch (e: Exception) {
            throw UnsupportedArchiveException("Unable to extract $normalizedTarget from ${file.name}: ${e.message}", e)
        }
    }

    private fun normalizeEntryName(raw: String): String =
        raw.replace('\\', '/').trimStart('/')

    private fun isIgnoredEntry(normalizedName: String): Boolean =
        normalizedName.isEmpty() ||
            normalizedName.startsWith("__MACOSX/") ||
            normalizedName.substringAfterLast('/').startsWith("._")

    private fun isImageEntry(normalizedName: String): Boolean {
        val ext = normalizedName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return ext.isNotEmpty() && ext in IMAGE_EXTENSIONS
    }

    private fun readHeaderBytes(file: File, count: Int): ByteArray = runCatching {
        FileInputStream(file).use { fis ->
            val buf = ByteArray(count)
            val read = fis.read(buf)
            if (read <= 0) ByteArray(0) else buf.copyOf(read)
        }
    }.getOrDefault(ByteArray(0))

    private fun startsWith(data: ByteArray, prefix: ByteArray): Boolean {
        if (data.size < prefix.size) return false
        for (i in prefix.indices) {
            if (data[i] != prefix[i]) return false
        }
        return true
    }
}
