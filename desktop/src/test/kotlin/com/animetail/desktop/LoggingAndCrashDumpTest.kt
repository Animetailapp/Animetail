package com.animetail.desktop

import android.util.Log
import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.CrashLogger
import eu.kanade.tachiyomi.util.CrashLogUtil
import logcat.LogPriority
import logcat.LogcatBridge
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class LoggingAndCrashDumpTest {

    @Test
    fun `android Log writes to app_log and crash_log and dumpLogs includes both`(@TempDir tempDir: File) {
        val paths = AppPaths(tempDir)
        paths.ensureDirectories()
        CrashLogger.configure(paths)
        LogcatBridge.configure(paths, LogPriority.VERBOSE)

        val err = IllegalStateException("test-extension-boom")
        Log.i("ExtInfo", "hello-info-log")
        Log.e("ExtError", "extension-failed", err)

        val appLog = File(paths.logsDir, "app.log")
        val crashLog = File(paths.logsDir, "crash.log")
        assertTrue(appLog.exists(), "app.log should be created by LogcatBridge")
        assertTrue(crashLog.exists(), "crash.log should be created by android.util.Log.e with Throwable")

        val appText = appLog.readText(Charsets.UTF_8)
        assertTrue(appText.contains("hello-info-log"))
        assertTrue(appText.contains("extension-failed"))
        assertTrue(appText.contains("test-extension-boom"))

        val crashText = crashLog.readText(Charsets.UTF_8)
        assertTrue(crashText.contains("source=ExtError"))
        assertTrue(crashText.contains("test-extension-boom"))

        val dumped = CrashLogUtil(paths.logsDir).dumpLogs()
        val dumpedText = dumped.readText(Charsets.UTF_8)
        assertTrue(dumpedText.contains("--- Crash Log"))
        assertTrue(dumpedText.contains("test-extension-boom"))
        assertTrue(dumpedText.contains("--- App Log"))
        assertTrue(dumpedText.contains("hello-info-log"))
    }
}
