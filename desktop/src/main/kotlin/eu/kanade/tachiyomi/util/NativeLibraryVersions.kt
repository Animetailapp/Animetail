package eu.kanade.tachiyomi.util

/**
 * Desktop native library version reporter (queries mpv/ffmpeg CLI when installed on PATH).
 */
object NativeLibraryVersions {

    private const val MPV_FALLBACK = "libmpv (desktop)"
    private const val LIBPLACEBO_FALLBACK = "system"
    private const val FFMPEG_FALLBACK = "system"

    val mpv: String by lazy {
        queryFirstLine("mpv", "--version")
            ?.substringBefore('\n')
            ?.orFallback(MPV_FALLBACK)
            ?: MPV_FALLBACK
    }

    val libPlacebo: String
        get() = LIBPLACEBO_FALLBACK

    val ffmpeg: String by lazy {
        queryFirstLine("ffmpeg", "-version")
            ?.substringBefore('\n')
            ?.orFallback(FFMPEG_FALLBACK)
            ?: FFMPEG_FALLBACK
    }

    private fun queryFirstLine(vararg cmd: String): String? = runCatching {
        val process = ProcessBuilder(*cmd).redirectErrorStream(true).start()
        val line = process.inputStream.bufferedReader().use { it.readLine() }
        process.waitFor()
        line?.takeIf { process.exitValue() == 0 }
    }.getOrNull()

    private fun String?.orFallback(fallback: String): String =
        this?.takeUnless { it.isBlank() || it.startsWith("%") } ?: fallback
}
