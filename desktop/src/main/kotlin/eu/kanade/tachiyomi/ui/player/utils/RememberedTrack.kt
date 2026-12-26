package eu.kanade.tachiyomi.ui.player.utils

import kotlinx.serialization.Serializable

/**
 * Pure JVM track entry matching Android's `PlayerViewModel.VideoTrack`.
 */
data class PlayerVideoTrack(
    val id: Int,
    val name: String,
    val language: String? = null,
)

/**
 * 1:1 desktop port of Android's `eu.kanade.tachiyomi.ui.player.utils.RememberedTrack`.
 */
@Serializable
data class RememberedTrack(
    val name: String = "",
    val language: String? = null,
    val off: Boolean = false,
) {
    fun findIn(tracks: List<PlayerVideoTrack>): PlayerVideoTrack? {
        if (off) return null
        val candidates = tracks.filter { track ->
            languageOf(track).let {
                it == null || language == null || it == language
            }
        }
        if (name.isNotBlank()) {
            candidates.firstOrNull { it.name.equals(name, ignoreCase = true) }?.let { return it }
        }
        val targetWords = words(name)
        candidates.firstOrNull { targetWords.isNotEmpty() && words(it.name) == targetWords }?.let { return it }
        val sameLanguage = language?.let { lang -> candidates.filter { languageOf(it) == lang } }.orEmpty()
        return sameLanguage.maxByOrNull { similarity(targetWords, words(it.name)) }
    }

    companion object {
        val OFF = RememberedTrack(off = true)

        fun of(track: PlayerVideoTrack): RememberedTrack =
            RememberedTrack(name = track.name, language = languageOf(track))

        private fun languageOf(track: PlayerVideoTrack): String? =
            LanguageTags.normalize(track.language) ?: LanguageTags.normalize(track.name)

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
