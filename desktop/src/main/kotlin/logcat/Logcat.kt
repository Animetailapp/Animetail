package logcat

import com.animetail.desktop.core.AppPaths
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure-JVM implementation of `square/logcat` used across Android modules.
 */
enum class LogPriority(val priorityInt: Int) {
    VERBOSE(2),
    DEBUG(3),
    INFO(4),
    WARN(5),
    ERROR(6),
    ASSERT(7),
}

object LogcatBridge {
    private const val MAX_LOG_BYTES = 2_097_152L

    @Volatile
    var minPriority: LogPriority = LogPriority.INFO

    @Volatile
    private var logFile: File? = null

    fun configure(paths: AppPaths, minPriority: LogPriority = LogPriority.INFO) {
        paths.logsDir.mkdirs()
        logFile = File(paths.logsDir, "app.log")
        this.minPriority = minPriority
    }

    @Synchronized
    fun emit(priority: LogPriority, tag: String, message: String) {
        if (priority.priorityInt < minPriority.priorityInt) return
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        val line = "[$timestamp] [${priority.name}/$tag] $message\n"
        if (priority.priorityInt >= LogPriority.WARN.priorityInt) {
            runCatching { System.err.print(line) }
        }
        val target = logFile ?: return
        runCatching {
            if (target.exists() && target.length() > MAX_LOG_BYTES) {
                val rotated = File(target.parentFile, "app.log.1")
                if (rotated.exists()) rotated.delete()
                target.renameTo(rotated)
            }
            target.appendText(line, Charsets.UTF_8)
        }
    }
}

fun Throwable.asLog(): String = stackTraceToString()

inline fun Any.logcat(
    priority: LogPriority = LogPriority.DEBUG,
    tag: String? = null,
    message: () -> String,
) {
    val resolvedTag = tag ?: this::class.java.simpleName.ifBlank { "Animetail" }
    LogcatBridge.emit(priority, resolvedTag, message())
}

inline fun logcat(
    tag: String,
    priority: LogPriority = LogPriority.DEBUG,
    message: () -> String,
) {
    LogcatBridge.emit(priority, tag, message())
}
