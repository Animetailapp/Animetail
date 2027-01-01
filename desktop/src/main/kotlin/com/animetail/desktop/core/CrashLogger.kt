package com.animetail.desktop.core

import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashLogger {
    private const val MAX_LOG_BYTES = 1_048_576L
    private const val LOG_FILE_NAME = "crash.log"
    private const val ROTATED_LOG_FILE_NAME = "crash.log.1"

    @Volatile
    private var configuredPaths: AppPaths? = null

    fun configure(paths: AppPaths) {
        configuredPaths = paths
        runCatching { paths.logsDir.mkdirs() }
    }

    @Synchronized
    fun logIfConfigured(source: String, error: Throwable) {
        val p = configuredPaths ?: return
        log(p, source, error)
    }

    @Synchronized
    fun log(paths: AppPaths, source: String, error: Throwable): File {
        configuredPaths = paths
        val logFile = File(paths.logsDir, LOG_FILE_NAME)
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        val threadName = Thread.currentThread().name
        val entry = buildString {
            appendLine("=== [$timestamp] source=$source thread=$threadName ===")
            appendLine(error.stackTraceToString().trimEnd())
            appendLine()
        }
        runCatching {
            paths.logsDir.mkdirs()
            if (logFile.exists() && logFile.length() > MAX_LOG_BYTES) {
                val rotated = File(paths.logsDir, ROTATED_LOG_FILE_NAME)
                if (rotated.exists()) rotated.delete()
                logFile.renameTo(rotated)
            }
            logFile.appendText(entry, Charsets.UTF_8)
        }
        runCatching {
            System.err.print(entry)
        }
        return logFile
    }
}
