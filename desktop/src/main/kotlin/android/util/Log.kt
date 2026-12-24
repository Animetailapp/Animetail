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
        if (level == "E" || level == "WTF") {
            System.err.println("[$level/${tag ?: "App"}] ${msg.orEmpty()}")
            tr?.printStackTrace(System.err)
        }
        return 0
    }
}
