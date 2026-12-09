package eu.kanade.tachiyomi.ui.player.loader

import eu.kanade.tachiyomi.animesource.model.Video

/**
 * User defined order of the audio and quality options found in video titles, such as "Dub" in
 * "[Dub] 1080p" or "720p", stored as comma separated names like the hoster priority.
 *
 * Videos are ordered by their audio option, then by their quality. A video with a disabled
 * option goes after every other one of its hoster.
 */
class VideoOptionPriority(rawOrder: String, rawDisabled: String = "") {

    private val order = HosterPriority.parseNames(rawOrder)
    private val disabled = HosterPriority.parseNames(rawDisabled)

    val isEmpty: Boolean get() = order.isEmpty() && disabled.isEmpty()

    /**
     * [videos] in the saved order. The extension's preferred mark is dropped once an order is
     * saved, so it can't pick a video the user put lower.
     */
    fun sort(videos: List<Video>): List<Video> {
        if (isEmpty) return videos
        return videos
            .sortedWith(
                compareBy<Video> { isDisabled(it.videoTitle) }
                    .thenBy { rank(audioOf(it.videoTitle)) }
                    .thenBy { rank(qualityOf(it.videoTitle)) },
            )
            .map { if (it.preferred) it.copy(preferred = false) else it }
    }

    private fun isDisabled(title: String): Boolean =
        listOfNotNull(audioOf(title), qualityOf(title)).any { option -> disabled.any { it.equals(option, true) } }

    private fun rank(option: String?): Int {
        val index = option?.let { name -> order.indexOfFirst { it.equals(name, ignoreCase = true) } } ?: -1
        return if (index == -1) order.size else index
    }

    companion object {
        // "[Sub]", "(dub)", "SUB HLS", "Dub - 720p"
        private val AUDIO = Regex("""\b(sub|dub|dual|raw|latino|castellano)\b""", RegexOption.IGNORE_CASE)
        private val QUALITY = Regex("""\b(\d{3,4})p\b""", RegexOption.IGNORE_CASE)

        fun audioOf(title: String): String? =
            AUDIO.find(title)?.value?.lowercase()?.replaceFirstChar { it.uppercase() }

        fun qualityOf(title: String): String? = QUALITY.find(title)?.groupValues?.get(1)?.let { "${it}p" }

        /**
         * The options of [titles] to show in the priority list: audio options in the order they
         * appear, then qualities from the highest.
         */
        fun optionsOf(titles: List<String>): List<String> {
            val audio = titles.mapNotNull(::audioOf).distinct()
            val qualities = titles.mapNotNull(::qualityOf).distinct().sortedByDescending {
                it.removeSuffix("p").toInt()
            }
            return audio + qualities
        }
    }
}
