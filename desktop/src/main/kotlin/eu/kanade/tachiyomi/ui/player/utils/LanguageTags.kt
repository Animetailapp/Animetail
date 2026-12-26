package eu.kanade.tachiyomi.ui.player.utils

import java.util.Locale
import java.util.MissingResourceException

/**
 * 1:1 desktop port of Android's `LanguageTags`.
 * Normalizes the language spellings found in containers, extensions and preferences to an
 * ISO 639-1 code, so languages from different places can be compared.
 */
object LanguageTags {

    private val ALIASES = mapOf(
        "jp" to "ja",
    )

    private val ISO_639_2_B = mapOf(
        "alb" to "sq", "arm" to "hy", "baq" to "eu", "bur" to "my", "chi" to "zh", "cze" to "cs",
        "dut" to "nl", "fre" to "fr", "geo" to "ka", "ger" to "de", "gre" to "el", "ice" to "is",
        "mac" to "mk", "mao" to "mi", "may" to "ms", "per" to "fa", "rum" to "ro", "slo" to "sk",
        "tib" to "bo", "wel" to "cy",
    )

    private val ISO3_TO_ISO1: Map<String, String> by lazy {
        Locale.getISOLanguages().mapNotNull { iso1 ->
            iso3(Locale.forLanguageTag(iso1))?.let { it to iso1 }
        }.toMap() + ISO_639_2_B
    }

    private val ENGLISH_NAME_TO_ISO1: Map<String, String> by lazy {
        Locale.getISOLanguages().associateBy { iso1 ->
            Locale.forLanguageTag(iso1).getDisplayLanguage(Locale.ENGLISH).lowercase(Locale.ROOT)
        }
    }

    val COMMON_AUDIO_LANGUAGES = listOf(
        "ja", "en", "zh", "ko", "es", "pt", "fr", "de", "it", "ru", "ar", "hi", "id", "th", "vi", "tr", "pl",
    )

    fun normalize(tag: String?): String? {
        val trimmed = tag?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val primary = trimmed.split('-', '_', ' ', '(').first().lowercase(Locale.ROOT)
        ALIASES[primary]?.let { return it }
        return when (primary.length) {
            2 -> primary.takeIf { iso3(Locale.forLanguageTag(it)) != null }
            3 -> ISO3_TO_ISO1[primary]
            else -> ENGLISH_NAME_TO_ISO1[primary]
        }
    }

    fun parseList(value: String): List<String> =
        value.split(",").mapNotNull { normalize(it) }.distinct()

    fun displayName(tag: String, inLocale: Locale = Locale.getDefault()): String {
        val locale = Locale.forLanguageTag(tag)
        return locale.getDisplayLanguage(inLocale).ifEmpty { tag }
            .replaceFirstChar { it.titlecase(inLocale) }
    }

    fun toMpvAlang(languages: List<String>): String =
        languages.map(String::trim).filter(String::isNotEmpty).flatMap { code ->
            listOfNotNull(code, iso3(Locale.forLanguageTag(code)))
        }.distinct().joinToString(",")

    private fun iso3(locale: Locale): String? = try {
        locale.isO3Language.takeIf { it.isNotEmpty() }
    } catch (_: MissingResourceException) {
        null
    }
}
