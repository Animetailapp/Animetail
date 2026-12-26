package eu.kanade.tachiyomi.util.storage

import android.content.Context
import com.hippo.unifile.UniFile
import eu.kanade.tachiyomi.util.lang.Hash
import java.io.File
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CodingErrorAction

/**
 * Pure-JVM desktop replacement for Android `DiskUtil`.
 */
object DiskUtil {

    fun getExternalStorages(context: Context): List<File> {
        return File.listRoots()?.filter { it.exists() && it.canRead() }.orEmpty()
    }

    fun hashKeyForDisk(key: String): String {
        return Hash.md5(key)
    }

    fun getDirectorySize(f: File): Long {
        var size: Long = 0
        if (f.isDirectory) {
            for (file in f.listFiles().orEmpty()) {
                size += getDirectorySize(file)
            }
        } else if (f.exists()) {
            size = f.length()
        }
        return size
    }

    fun getTotalStorageSpace(file: File): Long {
        return try {
            val total = file.totalSpace
            if (total > 0L) total else -1L
        } catch (_: Exception) {
            -1L
        }
    }

    fun getAvailableStorageSpace(file: File): Long {
        return try {
            val usable = file.usableSpace
            if (usable >= 0L) usable else -1L
        } catch (_: Exception) {
            -1L
        }
    }

    fun getAvailableStorageSpace(f: UniFile): Long {
        return getAvailableStorageSpace(f.backingFile)
    }

    fun getTotalStorageSpace(f: UniFile): Long {
        return getTotalStorageSpace(f.backingFile)
    }

    fun createNoMediaFile(dir: UniFile?, context: Context?) {
        if (dir != null && dir.exists()) {
            if (dir.findFile(NOMEDIA_FILE) == null) {
                dir.createFile(NOMEDIA_FILE)
            }
        }
    }

    fun buildValidFilename(
        origName: String,
        maxBytes: Int = MAX_FILE_NAME_BYTES,
        disallowNonAscii: Boolean = false,
    ): String {
        val name = origName.trim('.', ' ')
        if (name.isEmpty()) {
            return "(invalid)"
        }
        val sb = StringBuilder(name.length)
        name.forEach { c ->
            if (disallowNonAscii && c >= 0x80.toChar()) {
                sb.append(
                    c.toString().toByteArray(Charsets.UTF_8).joinToString("") { "%02x".format(it) },
                )
            } else if (isValidFatFilenameChar(c)) {
                sb.append(c)
            } else {
                sb.append('_')
            }
        }
        return truncateToLength(sb.toString(), maxBytes)
    }

    fun truncateToLength(s: String, maxBytes: Int): String {
        val charset = Charsets.UTF_8
        val decoder = charset.newDecoder()
        val sba = s.toByteArray(charset)
        if (sba.size <= maxBytes) {
            return s
        }
        val bb = ByteBuffer.wrap(sba, 0, maxBytes)
        val cb = CharBuffer.allocate(maxBytes)
        decoder.onMalformedInput(CodingErrorAction.IGNORE)
        decoder.decode(bb, cb, true)
        decoder.flush(cb)
        return String(cb.array(), 0, cb.position())
    }

    private fun isValidFatFilenameChar(c: Char): Boolean {
        if (0x00.toChar() <= c && c <= 0x1f.toChar()) {
            return false
        }
        return when (c) {
            '"', '*', '/', ':', '<', '>', '?', '\\', '|', 0x7f.toChar() -> false
            else -> true
        }
    }

    const val NOMEDIA_FILE = ".nomedia"
    const val MAX_FILE_NAME_BYTES = 240
}
