package eu.kanade.tachiyomi.ui.player.utils

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.util.Locale

/**
 * 1:1 desktop port of Android's `OriginalLanguageResolver`.
 * Resolves the original (production) language of a show from memo, tracker country, or metadata.
 */
object OriginalLanguageResolver {

    const val MEMO_KEY = "aniyomi.originalLanguage"

    enum class Origin(val key: String) {
        SOURCE("source"),
        TRACKER("tracker"),
        METADATA("metadata"),
        ;

        companion object {
            fun fromKey(key: String) = entries.firstOrNull { it.key == key }
        }
    }

    data class Resolved(val language: String, val origin: Origin) {
        fun encode() = "$language:${origin.key}"

        companion object {
            fun decode(value: String): Resolved? {
                val language = LanguageTags.normalize(value.substringBefore(':')) ?: return null
                val origin = Origin.fromKey(value.substringAfter(':', "")) ?: return null
                return Resolved(language, origin)
            }
        }
    }

    fun fromMemo(memo: JsonObject): String? {
        val value = (memo[MEMO_KEY] as? JsonPrimitive)?.takeIf { it.isString }?.content
        return LanguageTags.normalize(value)
    }

    fun fromCountryOfOrigin(country: String?): String? = when (country?.uppercase(Locale.ROOT)) {
        "JP" -> "ja"
        "CN", "TW", "HK" -> "zh"
        "KR" -> "ko"
        else -> null
    }

    fun fromMetadata(title: String, description: String?, sourceLanguage: String?): String? {
        val text = description.orEmpty()
        for (nativeTitle in nativeTitles(text)) {
            when (val script = scriptLanguage(nativeTitle)) {
                null -> if (nativeTitle.equals(title.trim().trim('*', '_').trim(), ignoreCase = true)) {
                    LanguageTags.normalize(sourceLanguage)?.let { return it }
                }

                "zh" -> return if (containsKana(title) || containsKana(text)) "ja" else script

                else -> return script
            }
        }
        scriptLanguage(title)?.let { script ->
            return if (script == "zh" && containsKana(text)) "ja" else script
        }
        return fromListedLanguages(text)
    }

    fun scriptLanguage(text: String): String? {
        var han = false
        var hangul = false
        var index = 0
        while (index < text.length) {
            val cp = text.codePointAt(index)
            when (Character.UnicodeScript.of(cp)) {
                Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA -> return "ja"
                Character.UnicodeScript.HANGUL -> hangul = true
                Character.UnicodeScript.HAN -> han = true
                else -> {}
            }
            index += Character.charCount(cp)
        }
        return when {
            hangul -> "ko"
            han -> "zh"
            else -> null
        }
    }

    fun nativeTitles(description: String): List<String> =
        description.lineSequence()
            .mapNotNull { line -> NATIVE_TITLE_LINE.find(line)?.groupValues?.get(1) }
            .map { it.trim().trim('*', '_').trim() }
            .filter { it.isNotEmpty() && it != "null" }
            .toList()

    private fun containsKana(text: String): Boolean =
        text.codePoints().anyMatch { cp ->
            val script = Character.UnicodeScript.of(cp)
            script == Character.UnicodeScript.HIRAGANA || script == Character.UnicodeScript.KATAKANA
        }

    private fun fromListedLanguages(description: String): String? {
        val listed = description.lineSequence()
            .mapNotNull { line -> LANGUAGES_LINE.find(line)?.groupValues?.get(1) }
            .firstOrNull()
            ?: return null
        val eastAsian = listed.split(',', '/', '|')
            .mapNotNull { LanguageTags.normalize(it) }
            .filter { it in EAST_ASIAN }
            .distinct()
        return eastAsian.singleOrNull()
    }

    private val EAST_ASIAN = setOf("ja", "zh", "ko")

    private val NATIVE_TITLE_LINE = Regex(
        """^[\s*_\-•]*(?:(?:native|original|japanese)\s+(?:title|name)s?|(?:nome|titolo)\s+originale|""" +
            """t[ií]tulo\s+original)[\s*_]*[:：][\s*_]*(.+)$""",
        RegexOption.IGNORE_CASE,
    )

    private val LANGUAGES_LINE = Regex(
        """^[\s*_\-•]*available\s+(?:dub\s+|audio\s+)?languages?[\s*_]*[:：](.+)$""",
        RegexOption.IGNORE_CASE,
    )
}
