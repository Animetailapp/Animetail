package eu.kanade.tachiyomi.util.storage

import android.content.Context
import java.io.File
import java.net.URI

val Context.cacheImageDir: File
    get() = File(getCacheDir(), "shared_image")

/**
 * Returns the file URI for desktop JVM compatibility.
 */
fun File.getUriCompat(@Suppress("UNUSED_PARAMETER") context: Context): URI = toURI()

/**
 * Copies this file to the given [target] file while marking the file as read-only.
 */
fun File.copyAndSetReadOnlyTo(target: File, overwrite: Boolean = false, bufferSize: Int = DEFAULT_BUFFER_SIZE): File {
    if (!this.exists()) {
        throw NoSuchFileException(file = this, reason = "The source file doesn't exist.")
    }

    if (target.exists()) {
        if (!overwrite) {
            throw FileAlreadyExistsException(
                file = this,
                other = target,
                reason = "The destination file already exists.",
            )
        } else if (!target.delete()) {
            throw FileAlreadyExistsException(
                file = this,
                other = target,
                reason = "Tried to overwrite the destination, but failed to delete it.",
            )
        }
    }

    if (this.isDirectory) {
        if (!target.mkdirs()) {
            throw FileSystemException(file = this, other = target, reason = "Failed to create target directory.")
        }
    } else {
        target.parentFile?.mkdirs()

        this.inputStream().use { input ->
            target.outputStream().use { output ->
                input.copyTo(output, bufferSize)
            }
        }
        target.setReadOnly()
    }

    return target
}
