package eu.kanade.tachiyomi.ui.player.utils

import eu.kanade.tachiyomi.ui.player.PlayerViewModel.VideoTrack
import kotlinx.serialization.Serializable

/**
 * A subtitle or audio track the user picked, kept to pick the same one in later videos of the
 * source. Track ids and the numbering in names change between videos and reloads, so only the
 * name and language are kept.
 *
 * @property off the user turned the track type off.
 */
@Serializable
data class RememberedTrack(
    val name: String = "",
    val language: String? = null,
    val off: Boolean = false,
) {

    /**
     * The track in [tracks] that is the one remembered: same name, else the same name once
     * numbering is ignored, else the closest name among the tracks in the same language. A track
     * in another language never matches, whatever its name.
     *
     * @return null when no track is a safe match, or when the user turned the type [off].
     */
    fun findIn(tracks: List<VideoTrack>): VideoTrack? {
        if (off) return null
        val candidates = tracks.filter { track ->
            languageOf(track).let {
                it == null || language == null ||
                    it == language
            }
        }
        if (name.isNotBlank()) {
            candidates.firstOrNull { it.name.equals(name, ignoreCase = true) }?.let { return it }
        }

        val words = words(name)
        candidates.firstOrNull { words.isNotEmpty() && words(it.name) == words }?.let { return it }

        val sameLanguage = language?.let { lang -> candidates.filter { languageOf(it) == lang } }.orEmpty()
        return sameLanguage.maxByOrNull { similarity(words, words(it.name)) }
    }

    companion object {
        val OFF = RememberedTrack(off = true)

        fun of(track: VideoTrack): RememberedTrack =
            RememberedTrack(name = track.name, language = languageOf(track))

        private fun languageOf(track: VideoTrack): String? =
            LanguageTags.normalize(track.language) ?: LanguageTags.normalize(track.name)

        // "Spanish (Track 37 (SPA))" and "Spanish (Track 12 (SPA))" are the same track
        private val NUMBERING = Regex("""\btrack\b|\d+""", RegexOption.IGNORE_CASE)
        private val SEPARATORS = Regex("""[^\p{L}]+""")

        private fun words(name: String): Set<String> =
            name.replace(NUMBERING, " ").lowercase().split(SEPARATORS).filter { it.isNotEmpty() }.toSet()

        private fun similarity(a: Set<String>, b: Set<String>): Float {
            val union = (a + b).size
            return if (union == 0) 0f else (a intersect b).size.toFloat() / union
        }
    }
}
