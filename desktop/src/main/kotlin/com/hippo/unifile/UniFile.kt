package com.hippo.unifile

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.URI
import java.net.URLConnection

/**
 * Pure-JVM implementation of `com.hippo.unifile.UniFile` backed by `java.io.File`.
 * Preserves the exact public API consumed by `core/common`, `core/archive`, `domain`, and `source-local`.
 */
open class UniFile(val backingFile: File) {

    val filePath: String
        get() = backingFile.absolutePath

    val name: String
        get() = backingFile.name

    val uri: URI
        get() = backingFile.toURI()

    val type: String?
        get() = if (backingFile.isDirectory) {
            null
        } else {
            URLConnection.guessContentTypeFromName(backingFile.name)
        }

    val parentFile: UniFile?
        get() = backingFile.parentFile?.let(::UniFile)

    val extension: String?
        get() = name.substringAfterLast('.', "").takeIf { it.isNotEmpty() && name.contains('.') }

    val nameWithoutExtension: String
        get() = name.substringBeforeLast('.')

    fun exists(): Boolean = backingFile.exists()

    fun isFile(): Boolean = backingFile.isFile

    fun isDirectory(): Boolean = backingFile.isDirectory

    fun canRead(): Boolean = backingFile.canRead()

    fun canWrite(): Boolean = backingFile.canWrite()

    fun length(): Long = backingFile.length()

    fun lastModified(): Long = backingFile.lastModified()

    fun listFiles(): Array<UniFile>? = backingFile.listFiles()?.map(::UniFile)?.toTypedArray()

    fun listFiles(filter: FilenameFilter): Array<UniFile>? =
        backingFile.listFiles { _, childName -> filter.accept(this, childName) }
            ?.map(::UniFile)
            ?.toTypedArray()

    @JvmOverloads
    fun findFile(displayName: String, ignoreCase: Boolean = false): UniFile? {
        if (!ignoreCase) {
            val direct = File(backingFile, displayName)
            return if (direct.exists()) UniFile(direct) else null
        }
        val match = backingFile.listFiles()?.firstOrNull { it.name.equals(displayName, ignoreCase = true) }
        return match?.let(::UniFile)
    }

    fun createFile(displayName: String): UniFile? {
        if (!backingFile.exists()) backingFile.mkdirs()
        val target = File(backingFile, displayName)
        return runCatching {
            target.parentFile?.mkdirs()
            if (target.exists() || target.createNewFile()) UniFile(target) else null
        }.getOrNull()
    }

    fun createDirectory(displayName: String): UniFile? {
        val target = File(backingFile, displayName)
        return if (target.isDirectory || target.mkdirs()) UniFile(target) else null
    }

    fun delete(): Boolean = backingFile.deleteRecursively()

    fun renameTo(displayName: String): Boolean {
        val parent = backingFile.parentFile ?: return false
        val target = File(parent, displayName)
        return backingFile.renameTo(target)
    }

    fun openInputStream(): InputStream = FileInputStream(backingFile)

    @JvmOverloads
    fun openOutputStream(append: Boolean = false): OutputStream {
        backingFile.parentFile?.mkdirs()
        return FileOutputStream(backingFile, append)
    }

    fun openFilePath(): String = backingFile.absolutePath

    override fun equals(other: Any?): Boolean =
        other is UniFile && backingFile.absoluteFile == other.backingFile.absoluteFile

    override fun hashCode(): Int = backingFile.absoluteFile.hashCode()

    override fun toString(): String = backingFile.toString()

    fun interface FilenameFilter {
        fun accept(dir: UniFile, filename: String): Boolean
    }

    companion object {
        @JvmStatic
        fun fromFile(file: File?): UniFile? = file?.let(::UniFile)

        @JvmStatic
        fun fromUri(uri: URI?): UniFile? = uri?.let {
            runCatching { UniFile(File(it)) }.getOrNull()
        }

        @JvmStatic
        fun fromUri(@Suppress("UNUSED_PARAMETER") context: Any?, uri: URI?): UniFile? = fromUri(uri)

        @JvmStatic
        fun fromSingleUri(@Suppress("UNUSED_PARAMETER") context: Any?, uri: URI?): UniFile? = fromUri(uri)
    }
}
