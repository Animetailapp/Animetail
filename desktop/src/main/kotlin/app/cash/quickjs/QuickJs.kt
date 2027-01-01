package app.cash.quickjs

import org.mozilla.javascript.Context
import org.mozilla.javascript.NativeArray
import org.mozilla.javascript.NativeObject
import org.mozilla.javascript.ScriptableObject
import org.mozilla.javascript.Undefined
import java.io.Closeable

/**
 * Pure-JVM implementation of `app.cash.quickjs.QuickJs` backed by Mozilla Rhino.
 * Exposes the same binary API used by Tachiyomi/Aniyomi extensions and `JavaScriptEngine`.
 */
class QuickJs private constructor() : Closeable {

    private var closed = false
    private val scope: ScriptableObject

    init {
        val cx = Context.enter()
        try {
            cx.optimizationLevel = -1
            cx.languageVersion = Context.VERSION_ES6
            scope = cx.initStandardObjects()
        } finally {
            Context.exit()
        }
    }

    fun evaluate(script: String): Any? = evaluate(script, "<eval>")

    @Synchronized
    fun evaluate(script: String, fileName: String): Any? {
        check(!closed) { "QuickJs instance is already closed" }
        val cx = Context.enter()
        return try {
            cx.optimizationLevel = -1
            cx.languageVersion = Context.VERSION_ES6
            val raw = cx.evaluateString(scope, script, fileName, 1, null)
            unwrapResult(raw)
        } finally {
            Context.exit()
        }
    }

    @Synchronized
    override fun close() {
        closed = true
    }

    private fun unwrapResult(value: Any?): Any? = when (value) {
        null, is Undefined -> null

        is Boolean, is String, is Int, is Long -> value

        is Double -> when {
            value.isFinite() && value == Math.rint(value) &&
                value >= Int.MIN_VALUE.toDouble() && value <= Int.MAX_VALUE.toDouble() -> value.toInt()

            else -> value
        }

        is Number -> {
            val d = value.toDouble()
            if (d.isFinite() && d == Math.rint(d) &&
                d >= Int.MIN_VALUE.toDouble() && d <= Int.MAX_VALUE.toDouble()
            ) {
                d.toInt()
            } else {
                d
            }
        }

        is NativeArray -> Array<Any?>(value.length.toInt()) { i ->
            unwrapResult(value.get(i, value))
        }

        is NativeObject -> {
            val map = LinkedHashMap<String, Any?>()
            for (id in value.ids) {
                val key = id.toString()
                map[key] = unwrapResult(value.get(key, value))
            }
            map
        }

        else -> value
    }

    companion object {
        @JvmStatic
        fun create(): QuickJs = QuickJs()
    }
}
