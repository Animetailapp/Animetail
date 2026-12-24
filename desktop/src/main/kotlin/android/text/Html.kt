package android.text

import org.jsoup.Jsoup

interface Spanned : CharSequence

class SimpleSpanned(private val text: String) : Spanned, CharSequence by text {
    override fun toString(): String = text
}

object Html {
    const val FROM_HTML_MODE_LEGACY = 0
    const val FROM_HTML_MODE_COMPACT = 63

    @JvmStatic
    fun fromHtml(source: String?): Spanned = SimpleSpanned(Jsoup.parse(source.orEmpty()).text())

    @JvmStatic
    fun fromHtml(source: String?, flags: Int): Spanned = fromHtml(source)
}
