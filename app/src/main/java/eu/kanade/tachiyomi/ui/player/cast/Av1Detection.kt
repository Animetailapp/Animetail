package eu.kanade.tachiyomi.ui.player.cast

import okhttp3.HttpUrl

/**
 * Recognizes AV1 video in HLS streams. Most cast devices can't decode it: they accept the video,
 * fail on its first frames and drop it.
 */
object Av1Detection {

    private val CODECS = Regex("""CODECS="([^"]*)"""")
    private val MAP_URI = Regex("""#EXT-X-MAP:.*URI="([^"]+)"""")
    private val AV1_SAMPLE_ENTRY = "av01".toByteArray(Charsets.US_ASCII)

    /** Whether a master playlist declares AV1 for every variant it lists codecs for. */
    fun declaredInPlaylist(playlist: String): Boolean {
        val codecs = CODECS.findAll(playlist).map { it.groupValues[1] }.toList()
        return codecs.isNotEmpty() && codecs.all { list -> list.split(',').any { it.trim().startsWith("av01") } }
    }

    /** The fMP4 initialization segment of a media playlist, which names its codecs. */
    fun initSegmentUrl(playlist: String, baseUrl: HttpUrl): HttpUrl? =
        MAP_URI.find(playlist)?.groupValues?.get(1)?.let(baseUrl::resolve)

    /** Whether an fMP4 initialization segment holds an AV1 sample entry. */
    fun isAv1InitSegment(bytes: ByteArray): Boolean {
        val last = bytes.size - AV1_SAMPLE_ENTRY.size
        return (0..last).any { start -> AV1_SAMPLE_ENTRY.indices.all { bytes[start + it] == AV1_SAMPLE_ENTRY[it] } }
    }
}
