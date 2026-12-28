package eu.kanade.tachiyomi.ui.player.utils

/**
 * Makes a video start at the last keyframe before its start position, without changing how precise the seeks
 * after that are. By default mpv decodes and drops everything between the two, which takes seconds in formats
 * such as AV1.
 *
 * The imprecise start is an option of the file being loaded, which mpv drops by itself when that file ends,
 * fails or is replaced. Only a video that does start needs [usual] set again.
 */
class StartSeekPrecision {

    /** The `hr-seek` value to set once the video starts, or null if no video has started at a keyframe. */
    @Volatile
    var usual: String? = null
        private set

    /**
     * Returns the options to load a video with. [current] is only read the first time: later, a video that is
     * still opening can have its own value in effect.
     */
    @Synchronized
    fun keyframeOptions(current: () -> String?): List<Pair<String, String>> {
        val precision = usual ?: current() ?: return emptyList()
        usual = precision
        return listOf("hr-seek" to "no")
    }
}
