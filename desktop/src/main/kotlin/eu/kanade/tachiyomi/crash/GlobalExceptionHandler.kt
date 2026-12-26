package eu.kanade.tachiyomi.crash

import com.animetail.desktop.core.AppPaths
import com.animetail.desktop.core.CrashLogger

class GlobalExceptionHandler(
    private val paths: AppPaths,
    private val onCrash: (Throwable) -> Unit = {},
) : Thread.UncaughtExceptionHandler {
    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        runCatching { CrashLogger.log(paths, thread.name, throwable) }
        onCrash(throwable)
    }

    companion object {
        fun install(paths: AppPaths, onCrash: (Throwable) -> Unit = {}) {
            Thread.setDefaultUncaughtExceptionHandler(GlobalExceptionHandler(paths, onCrash))
        }
    }
}
