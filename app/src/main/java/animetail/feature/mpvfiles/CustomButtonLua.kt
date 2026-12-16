package animetail.feature.mpvfiles

import androidx.annotation.Keep

@Keep
internal object CustomButtonLua {
    private val loaded = try {
        System.loadLibrary("animetail_lua")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    fun actionError(source: String): String? = syntaxError("return function() $source\nend")

    fun startupError(source: String): String? = syntaxError("$source\ndo end")

    private fun syntaxError(source: String): String? =
        if (loaded) nativeSyntaxError(source.encodeToByteArray())?.decodeToString() else null

    private external fun nativeSyntaxError(source: ByteArray): ByteArray?
}
