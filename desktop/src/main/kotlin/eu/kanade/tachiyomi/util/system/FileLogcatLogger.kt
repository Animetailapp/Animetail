package eu.kanade.tachiyomi.util.system

import logcat.LogPriority
import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Pure-JVM rotating file logger matching Android `FileLogcatLogger` location (`~/.animetail/logs`).
 */
class FileLogcatLogger(
    private val logDir: File = File(System.getProperty("user.home"), ".animetail/logs"),
    private val maxFileBytes: Long = 2L * 1024 * 1024,
) {

    private val lock = Any()
    private val timestampFmt = DateTimeFormatter.ISO_INSTANT.withZone(ZoneOffset.UTC)

    val currentLogFile: File
        get() = File(logDir, "animetail.log")

    fun log(priority: LogPriority, tag: String, message: String) {
        synchronized(lock) {
            runCatching {
                if (!logDir.exists()) logDir.mkdirs()
                val file = currentLogFile
                if (file.exists() && file.length() > maxFileBytes) {
                    val backup = File(logDir, "animetail.log.1")
                    if (backup.exists()) backup.delete()
                    file.renameTo(backup)
                }
                val ts = timestampFmt.format(Instant.now())
                file.appendText("$ts ${priority.name.first()}/$tag: $message\n", Charsets.UTF_8)
            }
        }
    }

    fun readRecentLines(maxLines: Int = 500): List<String> {
        synchronized(lock) {
            val file = currentLogFile
            if (!file.exists()) return emptyList()
            val lines = file.readLines(Charsets.UTF_8)
            return if (lines.size <= maxLines) lines else lines.takeLast(maxLines)
        }
    }

    fun clear() {
        synchronized(lock) {
            File(logDir, "animetail.log").delete()
            File(logDir, "animetail.log.1").delete()
        }
    }
}
