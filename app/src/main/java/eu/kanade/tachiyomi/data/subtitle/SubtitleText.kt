package eu.kanade.tachiyomi.data.subtitle

import eu.kanade.tachiyomi.ui.player.utils.LanguageTags
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset

/** Reads subtitle files, which are often in the legacy encoding of their language. */
internal object SubtitleText {

    private val LEGACY_ENCODINGS = mapOf(
        "ru" to "windows-1251", "uk" to "windows-1251", "bg" to "windows-1251", "mk" to "windows-1251",
        "sr" to "windows-1251", "be" to "windows-1251",
        "pl" to "windows-1250", "cs" to "windows-1250", "sk" to "windows-1250", "hu" to "windows-1250",
        "ro" to "windows-1250", "hr" to "windows-1250", "sl" to "windows-1250", "bs" to "windows-1250",
        "el" to "windows-1253", "tr" to "windows-1254", "he" to "windows-1255", "ar" to "windows-1256",
        "fa" to "windows-1256", "vi" to "windows-1258", "th" to "TIS-620",
        "et" to "windows-1257", "lv" to "windows-1257", "lt" to "windows-1257",
        "ja" to "Shift_JIS", "ko" to "EUC-KR",
    )

    /**
     * [bytes] as text with `\n` line endings: UTF-8 or UTF-16 when that is what they are, else in the
     * [declared] encoding, else in the one files in [language] mostly use.
     */
    fun decode(bytes: ByteArray, declared: String?, language: String): String {
        val text = decodeUnicode(bytes)
            ?: declared?.let(::charset)?.takeIf { it != Charsets.UTF_8 }?.let { decodeStrictly(bytes, it) }
            ?: String(bytes, charset(legacyEncoding(language)) ?: Charsets.ISO_8859_1)
        return text.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n').trimStart()
    }

    private fun decodeUnicode(bytes: ByteArray): String? {
        fun startsWith(vararg mark: Int) =
            bytes.size >= mark.size && mark.indices.all { bytes[it] == mark[it].toByte() }
        return when {
            startsWith(0xFF, 0xFE) -> String(bytes, Charsets.UTF_16LE)
            startsWith(0xFE, 0xFF) -> String(bytes, Charsets.UTF_16BE)
            else -> decodeStrictly(bytes, Charsets.UTF_8)
        }
    }

    private fun decodeStrictly(bytes: ByteArray, charset: Charset): String? = try {
        charset.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
    } catch (_: CharacterCodingException) {
        null
    }

    private fun legacyEncoding(language: String): String {
        val code = LanguageTags.normalize(language)
        if (code == "zh") {
            val isTraditional = listOf("tw", "hk", "hant").any { it in language.lowercase() }
            return if (isTraditional) "Big5" else "GB18030"
        }
        return LEGACY_ENCODINGS[code] ?: "windows-1252"
    }

    private fun charset(name: String): Charset? = try {
        Charset.forName(name.trim())
    } catch (_: IllegalArgumentException) {
        null
    }
}
