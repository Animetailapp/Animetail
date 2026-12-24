package com.animetail.desktop.player

import java.util.Locale

/**
 * 1:1 desktop port of Android's RememberedTrack.
 * Remembers an audio or subtitle track per anime by language & title (ignoring track numbering),
 * or remembers that the user explicitly turned the track type off.
 */
data class RememberedTrack(
    val title: String = "",
    val language: String? = null,
    val off: Boolean = false,
) {
    fun encode(): String = if (off) {
        OFF_TOKEN
    } else {
        "${language.orEmpty()}$DELIM$title"
    }

    fun findIn(tracks: List<MpvTrack>): MpvTrack? {
        if (off || tracks.isEmpty()) return null
        val normalizedTargetLang = normalizeLang(language)
        val candidates = tracks.filter { tr ->
            val trLang = languageOf(tr)
            trLang == null || normalizedTargetLang == null || trLang == normalizedTargetLang
        }
        if (title.isNotBlank()) {
            candidates.firstOrNull { it.title.equals(title, ignoreCase = true) }?.let { return it }
        }

        val targetWords = words(title)
        if (targetWords.isNotEmpty()) {
            candidates.firstOrNull { words(it.title) == targetWords }?.let { return it }
        }

        val sameLanguage = normalizedTargetLang?.let { lang ->
            candidates.filter { languageOf(it) == lang }
        }.orEmpty()
        return sameLanguage.maxByOrNull { similarity(targetWords, words(it.title)) }
    }

    companion object {
        private const val OFF_TOKEN = "__OFF__"
        private const val DELIM = "|||"

        val OFF = RememberedTrack(off = true)

        fun of(track: MpvTrack): RememberedTrack = RememberedTrack(
            title = track.title,
            language = languageOf(track),
            off = false,
        )

        fun decode(raw: String?): RememberedTrack? {
            if (raw.isNullOrBlank()) return null
            if (raw == OFF_TOKEN) return OFF
            val idx = raw.indexOf(DELIM)
            return if (idx >= 0) {
                val lang = raw.substring(0, idx).takeIf { it.isNotBlank() }
                val title = raw.substring(idx + DELIM.length)
                RememberedTrack(title = title, language = lang, off = false)
            } else {
                RememberedTrack(title = raw, language = normalizeLang(raw), off = false)
            }
        }

        private fun languageOf(track: MpvTrack): String? =
            normalizeLang(track.lang) ?: normalizeLang(track.title)

        private fun normalizeLang(raw: String?): String? {
            val cleaned = raw?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotBlank() } ?: return null
            return when {
                cleaned in setOf("jpn", "ja", "jp", "japanese", "japonés", "japones") -> "ja"
                cleaned in setOf("eng", "en", "english", "inglés", "ingles") -> "en"
                cleaned in setOf("spa", "es", "spanish", "español", "espanol", "lat", "castilian") -> "es"
                cleaned in setOf("por", "pt", "pt-br", "portuguese", "português", "portugues") -> "pt"
                cleaned in setOf("fre", "fra", "fr", "french", "français", "francais") -> "fr"
                cleaned in setOf("ger", "deu", "de", "german", "deutsch") -> "de"
                cleaned in setOf("ita", "it", "italian", "italiano") -> "it"
                cleaned in setOf("rus", "ru", "russian") -> "ru"
                cleaned in setOf("kor", "ko", "korean") -> "ko"
                cleaned in setOf("chi", "zho", "zh", "zh-cn", "zh-tw", "chinese") -> "zh"
                cleaned in setOf("ara", "ar", "arabic") -> "ar"
                cleaned in setOf("ind", "id", "in", "indonesian") -> "id"
                cleaned in setOf("tur", "tr", "turkish") -> "tr"
                cleaned in setOf("pol", "pl", "polish") -> "pl"
                cleaned in setOf("vie", "vi", "vietnamese") -> "vi"
                cleaned.length in 2..3 && cleaned.all { it.isLetter() } -> cleaned.take(2)
                else -> null
            }
        }

        private val NUMBERING = Regex("""\btrack\b|\d+""", RegexOption.IGNORE_CASE)
        private val SEPARATORS = Regex("""[^\p{L}]+""")

        private fun words(name: String): Set<String> =
            name.replace(NUMBERING, " ").lowercase(Locale.ROOT).split(SEPARATORS).filter { it.isNotEmpty() }.toSet()

        private fun similarity(a: Set<String>, b: Set<String>): Float {
            val union = (a + b).size
            return if (union == 0) 0f else (a intersect b).size.toFloat() / union
        }
    }
}
