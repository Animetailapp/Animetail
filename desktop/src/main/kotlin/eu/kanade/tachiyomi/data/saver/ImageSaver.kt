package eu.kanade.tachiyomi.data.saver

import java.io.File
import java.io.InputStream

class ImageSaver(
    private val defaultOutputDir: File = File(System.getProperty("user.home"), "Pictures/Animetail"),
) {
    fun saveImage(
        fileName: String,
        source: InputStream,
        outputDir: File = defaultOutputDir,
    ): File {
        outputDir.mkdirs()
        val safeName = sanitizeFileName(fileName)
        var target = File(outputDir, safeName)
        var counter = 1
        while (target.exists()) {
            val dot = safeName.lastIndexOf('.')
            val candidate = if (dot > 0) {
                "${safeName.substring(0, dot)}_$counter${safeName.substring(dot)}"
            } else {
                "${safeName}_$counter"
            }
            target = File(outputDir, candidate)
            counter++
        }
        source.use { input -> target.outputStream().use { out -> input.copyTo(out) } }
        return target
    }

    private fun sanitizeFileName(raw: String): String = raw
        .replace(Regex("""[\\/:*?"<>|]"""), "_")
        .trim()
        .ifBlank { "image_${System.currentTimeMillis()}.png" }
}
