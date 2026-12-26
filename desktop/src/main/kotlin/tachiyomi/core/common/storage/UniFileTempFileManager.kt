package tachiyomi.core.common.storage

import android.content.Context
import com.hippo.unifile.UniFile
import java.io.BufferedOutputStream
import java.io.File

/**
 * Pure-JVM desktop replacement for Android `UniFileTempFileManager`.
 */
class UniFileTempFileManager(
    context: Context,
) {

    private val dir = File(context.getCacheDir(), "tmp")

    fun createTempFile(file: UniFile): File {
        dir.mkdirs()

        val tempFile = File.createTempFile(
            file.nameWithoutExtension.orEmpty().padEnd(3, '_'),
            null,
            dir,
        )

        BufferedOutputStream(tempFile.outputStream()).use { tmpOut ->
            file.openInputStream().use { input ->
                input.copyTo(tmpOut, bufferSize = 8192)
            }
        }

        return tempFile
    }

    fun deleteTempFiles() {
        dir.deleteRecursively()
    }
}
