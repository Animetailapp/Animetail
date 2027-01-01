package android.util

object Log {
    const val VERBOSE = 2
    const val DEBUG = 3
    const val INFO = 4
    const val WARN = 5
    const val ERROR = 6
    const val ASSERT = 7

    @JvmStatic fun v(tag: String?, msg: String?): Int = log("V", tag, msg, null)

    @JvmStatic fun v(tag: String?, msg: String?, tr: Throwable?): Int = log("V", tag, msg, tr)

    @JvmStatic fun d(tag: String?, msg: String?): Int = log("D", tag, msg, null)

    @JvmStatic fun d(tag: String?, msg: String?, tr: Throwable?): Int = log("D", tag, msg, tr)

    @JvmStatic fun i(tag: String?, msg: String?): Int = log("I", tag, msg, null)

    @JvmStatic fun i(tag: String?, msg: String?, tr: Throwable?): Int = log("I", tag, msg, tr)

    @JvmStatic fun w(tag: String?, msg: String?): Int = log("W", tag, msg, null)

    @JvmStatic fun w(tag: String?, msg: String?, tr: Throwable?): Int = log("W", tag, msg, tr)

    @JvmStatic fun w(tag: String?, tr: Throwable?): Int = log("W", tag, tr?.message, tr)

    @JvmStatic fun e(tag: String?, msg: String?): Int = log("E", tag, msg, null)

    @JvmStatic fun e(tag: String?, msg: String?, tr: Throwable?): Int = log("E", tag, msg, tr)

    @JvmStatic fun wtf(tag: String?, msg: String?): Int = log("WTF", tag, msg, null)

    @JvmStatic fun wtf(tag: String?, msg: String?, tr: Throwable?): Int = log("WTF", tag, msg, tr)

    @JvmStatic fun getStackTraceString(tr: Throwable?): String = tr?.stackTraceToString().orEmpty()

    private fun log(level: String, tag: String?, msg: String?, tr: Throwable?): Int {
        val safeTag = tag ?: "App"
        val priority = when (level) {
            "V" -> logcat.LogPriority.VERBOSE
            "D" -> logcat.LogPriority.DEBUG
            "I" -> logcat.LogPriority.INFO
            "W" -> logcat.LogPriority.WARN
            "E" -> logcat.LogPriority.ERROR
            "WTF" -> logcat.LogPriority.ASSERT
            else -> logcat.LogPriority.INFO
        }
        val text = buildString {
            if (!msg.isNullOrEmpty()) append(msg)
            if (tr != null) {
                if (isNotEmpty()) append('\n')
                append(tr.stackTraceToString().trimEnd())
            }
        }
        if (text.isNotEmpty()) {
            runCatching { logcat.LogcatBridge.emit(priority, safeTag, text) }
        }
        if ((level == "E" || level == "WTF") && tr != null) {
            runCatching { com.animetail.desktop.core.CrashLogger.logIfConfigured(safeTag, tr) }
        }
        return 0
    }
}
