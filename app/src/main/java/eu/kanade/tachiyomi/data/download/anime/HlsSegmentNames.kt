package eu.kanade.tachiyomi.data.download.anime

import kotlinx.coroutines.CancellationException

/**
 * Some hosts name their HLS segments after images or fonts, which FFmpeg refuses by default.
 * `extension_picky` lets them through, but only the HLS demuxer has it: ffmpeg and ffprobe stop
 * with "Option extension_picky not found" on any other input, so it is passed only to inputs known
 * to be HLS.
 */
internal object HlsSegmentNames {

    const val ALLOW_ANY = "-extension_picky 0"

    /** The input options for an input that ffprobe found to be HLS or not. */
    fun inputOptions(isHls: Boolean): String = if (isHls) ALLOW_ANY else ""

    /**
     * Probes an input whose format isn't known yet. [probe] gets the extra input options to use:
     * none first, then [ALLOW_ANY] if that failed, since a playlist with such segments can't be read
     * without it. Inputs that aren't HLS never get the option unless they can't be read at all.
     */
    suspend fun <T> probe(probe: suspend (inputOptions: String) -> T): T = try {
        probe("")
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        probe(ALLOW_ANY)
    }
}
