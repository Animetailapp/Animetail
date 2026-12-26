package eu.kanade.tachiyomi.ui.player.utils

import java.util.Locale

/**
 * 1:1 desktop port of Android's `AudioLanguageTarget`.
 * Computes the audio language the player aims for on a given show.
 */
data class AudioLanguageTarget(
    val languages: List<String>,
    val preferOriginal: Boolean,
    val originalLanguage: String?,
    val dubLanguage: String?,
    val setForAnime: Boolean = false,
) {
    fun settingForLanguage(language: String): String =
        if (language == originalLanguage) AUDIO_LANGUAGE_ORIGINAL else language

    fun settingForLabel(label: String): String? = when (val audio = classify(label)) {
        LabelAudio.Original -> AUDIO_LANGUAGE_ORIGINAL
        is LabelAudio.Dub -> (audio.language ?: dubLanguage)?.let(::settingForLanguage)
        is LabelAudio.Language -> settingForLanguage(audio.language)
        LabelAudio.Multi, LabelAudio.Unknown -> null
    }

    internal sealed interface LabelAudio {
        data object Unknown : LabelAudio
        data object Original : LabelAudio
        data object Multi : LabelAudio
        data class Dub(val language: String?) : LabelAudio
        data class Language(val language: String) : LabelAudio
    }

    companion object {
        const val AUDIO_LANGUAGE_DEFAULT = ""
        const val AUDIO_LANGUAGE_ORIGINAL = "original"

        fun build(
            animeSetting: String,
            originalByDefault: Boolean,
            preferred: List<String>,
            originalLanguage: String?,
            sourceLanguage: String?,
        ): AudioLanguageTarget {
            val explicit = animeSetting
                .takeUnless { it == AUDIO_LANGUAGE_DEFAULT || it == AUDIO_LANGUAGE_ORIGINAL }
                ?.let(LanguageTags::normalize)
            val preferOriginal = explicit == null &&
                (animeSetting == AUDIO_LANGUAGE_ORIGINAL || originalByDefault)
            val first = explicit ?: originalLanguage?.takeIf { preferOriginal }
            return AudioLanguageTarget(
                languages = (listOfNotNull(first) + preferred).distinct(),
                preferOriginal = preferOriginal,
                originalLanguage = originalLanguage,
                dubLanguage = LanguageTags.normalize(sourceLanguage),
                setForAnime = animeSetting != AUDIO_LANGUAGE_DEFAULT,
            )
        }

        private val WORD = Regex("""[\p{L}]+""")

        private val ORIGINAL_WORDS = setOf(
            "sub", "subs", "subbed", "softsub", "hardsub", "ssub", "hsub", "raw", "original",
            "vostfr", "vose", "legendado", "subtitulado", "sottotitolato",
        )

        private val DUB_WORDS = mapOf(
            "dub" to null,
            "dubbed" to null,
            "dubs" to null,
            "dublado" to "pt",
            "doblado" to "es",
            "latino" to "es",
            "castellano" to "es",
            "vf" to "fr",
        )

        private val MULTI_PHRASES = listOf(Regex("""\bdual[\s-]?audio\b"""), Regex("""\bmulti[\s-]?audio\b"""))

        private val LABEL_LANGUAGE_CODES = mapOf("eng" to "en", "jpn" to "ja", "jap" to "ja", "ita" to "it")

        internal fun classify(label: String): LabelAudio {
            val lower = label.lowercase(Locale.ROOT)
            if (MULTI_PHRASES.any { it.containsMatchIn(lower) }) return LabelAudio.Multi

            val words = WORD.findAll(lower).map { it.value }.toList()
            val isOriginal = words.any { it in ORIGINAL_WORDS }
            val dubWord = words.firstOrNull { it in DUB_WORDS }
            val named = words.mapNotNull { word ->
                LABEL_LANGUAGE_CODES[word] ?: word.takeIf { it.length >= 4 }?.let(::languageForName)
            }.distinct()

            return when {
                isOriginal && dubWord == null -> LabelAudio.Original
                dubWord != null && !isOriginal -> LabelAudio.Dub(named.singleOrNull() ?: DUB_WORDS[dubWord])
                dubWord != null -> LabelAudio.Unknown
                named.size == 1 -> LabelAudio.Language(named.single())
                named.size > 1 -> LabelAudio.Multi
                else -> LabelAudio.Unknown
            }
        }

        private fun languageForName(word: String): String? {
            val code = LanguageTags.normalize(word) ?: return null
            val name = Locale.forLanguageTag(code).getDisplayLanguage(Locale.ENGLISH)
            return code.takeIf { name.equals(word, ignoreCase = true) }
        }
    }
}
