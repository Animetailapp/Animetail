package android.os

import java.util.Locale

/**
 * Pure JVM shim for `android.os.LocaleList` used by Android extension APKs.
 */
class LocaleList(private val locales: List<Locale>) {

    constructor(vararg list: Locale) : this(list.toList())

    fun get(index: Int): Locale = locales[index]

    fun size(): Int = locales.size

    fun isEmpty(): Boolean = locales.isEmpty()

    fun toLanguageTags(): String = locales.joinToString(",") { it.toLanguageTag() }

    override fun toString(): String = locales.joinToString(prefix = "[", postfix = "]") { it.toLanguageTag() }

    override fun equals(other: Any?): Boolean = other is LocaleList && locales == other.locales

    override fun hashCode(): Int = locales.hashCode()

    companion object {
        @JvmStatic
        fun getDefault(): LocaleList = LocaleList(listOf(Locale.getDefault()))

        @JvmStatic
        fun getAdjustedDefault(): LocaleList = getDefault()

        @JvmStatic
        fun forLanguageTags(list: String?): LocaleList {
            if (list.isNullOrBlank()) return LocaleList(emptyList())
            val parsed = list.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { Locale.forLanguageTag(it) }
            return LocaleList(parsed)
        }
    }
}
