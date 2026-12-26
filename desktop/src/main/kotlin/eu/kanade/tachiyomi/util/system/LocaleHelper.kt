package eu.kanade.tachiyomi.util.system

import android.content.Context
import com.animetail.desktop.i18n.LocaleManager
import tachiyomi.i18n.MR
import java.util.Locale

/**
 * Pure-JVM desktop adaptation of Android `LocaleHelper`.
 */
object LocaleHelper {

    val comparator = { a: String, b: String ->
        when {
            a == "all" && b == "all" -> 0
            a == "all" -> -1
            b == "all" -> 1
            else -> getLocalizedDisplayName(a).compareTo(getLocalizedDisplayName(b))
        }
    }

    fun getSourceDisplayName(lang: String?, @Suppress("UNUSED_PARAMETER") context: Context? = null): String {
        val strings = LocaleManager.currentStrings.value
        return when (lang) {
            LAST_USED_KEY -> strings.get(MR.strings.last_used_source.key)
            PINNED_KEY -> strings.get(MR.strings.pinned_sources.key)
            "other" -> strings.get(MR.strings.other_source.key)
            "all" -> strings.get(MR.strings.multi_lang.key)
            else -> getLocalizedDisplayName(lang)
        }
    }

    fun getDisplayName(lang: String): String {
        val normalizedLang = when (lang) {
            "zh-CN" -> "zh-Hans"
            "zh-TW" -> "zh-Hant"
            else -> lang
        }
        return Locale.forLanguageTag(normalizedLang).displayName
    }

    fun getLocalizedDisplayName(lang: String?): String {
        if (lang == null) return ""
        val locale = when (lang) {
            "" -> Locale.getDefault()
            "zh-CN" -> Locale.forLanguageTag("zh-Hans")
            "zh-TW" -> Locale.forLanguageTag("zh-Hant")
            else -> Locale.forLanguageTag(lang)
        }
        return locale.getDisplayName(locale).replaceFirstChar { it.uppercase(locale) }
    }

    fun getDefaultEnabledLanguages(): Set<String> {
        return setOf("all", "en", Locale.getDefault().language)
    }

    fun getSimpleLocaleDisplayName(): String {
        return Locale.getDefault().displayLanguage
    }
}

internal const val PINNED_KEY = "pinned"
internal const val LAST_USED_KEY = "last_used"
