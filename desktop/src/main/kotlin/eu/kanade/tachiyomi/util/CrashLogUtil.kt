package eu.kanade.tachiyomi.util

import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Pure-JVM desktop crash/debug log writer matching Android `CrashLogUtil`.
 */
class CrashLogUtil(
    private val logsDir: File = File(System.getProperty("user.home"), ".animetail/logs"),
) {

    fun dumpLogs(exception: Throwable? = null): File {
        if (!logsDir.exists()) logsDir.mkdirs()
        val file = File(logsDir, "animetail_crash_logs.txt")
        val text = buildString {
            appendLine(getDebugInfo())
            appendLine()
            if (exception != null) {
                appendLine("--- Exception ---")
                appendLine(exception.stackTraceToString())
                appendLine()
            }
            val appLog = File(logsDir, "app.log")
            if (appLog.exists()) {
                appendLine("--- App Log (last 200 lines) ---")
                appLog.readLines(Charsets.UTF_8).takeLast(200).forEach { appendLine(it) }
            }
        }
        file.writeText(text, Charsets.UTF_8)
        return file
    }

    fun getDebugInfo(): String {
        val now = DateTimeFormatter.ISO_INSTANT.withZone(ZoneOffset.UTC).format(Instant.now())
        val rt = Runtime.getRuntime()
        return buildString {
            appendLine("OS: ${System.getProperty("os.name")} ${System.getProperty("os.version")} (${System.getProperty("os.arch")})")
            appendLine("Java: ${System.getProperty("java.version")} (${System.getProperty("java.vendor")})")
            appendLine("Memory: ${(rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)}MB used / ${rt.maxMemory() / (1024 * 1024)}MB max")
            appendLine("Current time: $now")
            appendLine("MPV version: ${NativeLibraryVersions.mpv}")
            appendLine("Libplacebo version: ${NativeLibraryVersions.libPlacebo}")
            appendLine("FFmpeg version: ${NativeLibraryVersions.ffmpeg}")
        }.trimEnd()
    }
}
