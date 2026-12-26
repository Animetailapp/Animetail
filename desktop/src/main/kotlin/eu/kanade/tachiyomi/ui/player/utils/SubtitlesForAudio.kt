package eu.kanade.tachiyomi.ui.player.utils

import com.animetail.desktop.player.MpvTrack

/**
 * 1:1 desktop port of Android's `SubtitlesForAudio`.
 * Keeps subtitles in step with the audio for sources that ship one subtitle track per audio track
 * of the same subtitle language, e.g. "English (Japanese Audio)" and "English Dub".
 */
object SubtitlesForAudio {

    fun subtitleFor(subtitles: List<MpvTrack>, currentSubtitleId: Int, audio: MpvTrack): MpvTrack? {
        val current = subtitles.firstOrNull { it.id == currentSubtitleId } ?: return null
        val currentFor = audioLanguagesNamed(current.title)
        if (currentFor.isEmpty()) return null

        val audioLanguage = LanguageTags.normalize(audio.lang) ?: LanguageTags.normalize(audio.title)
            ?: return null
        if (audioLanguage in currentFor) return null

        val subtitleLanguage = subtitleLanguage(current) ?: return null
        return subtitles
            .filter { it.id != current.id && subtitleLanguage(it) == subtitleLanguage }
            .singleOrNull { audioLanguage in audioLanguagesNamed(it.title) }
    }

    private fun audioLanguagesNamed(name: String): Set<String> =
        AUDIO_MENTION.findAll(name).mapNotNull { LanguageTags.normalize(it.groupValues[1]) }.toSet()

    private fun subtitleLanguage(track: MpvTrack): String? =
        LanguageTags.normalize(track.lang) ?: LanguageTags.normalize(track.title)

    private val AUDIO_MENTION = Regex("""\b(\p{L}+)\s+(?:audio|dub(?:bed)?)\b""", RegexOption.IGNORE_CASE)
}
