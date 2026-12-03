package eu.kanade.tachiyomi.ui.player.cast

import com.google.android.gms.cast.HlsSegmentFormat
import com.google.android.gms.cast.HlsVideoSegmentFormat
import okhttp3.HttpUrl

/**
 * Segment formats of an HLS stream, as the cast receiver expects them: [audio] is a
 * [HlsSegmentFormat] and [video] a [HlsVideoSegmentFormat]. The receiver can't tell them apart on
 * its own: it reads segments as packed AAC unless told otherwise, so MPEG-TS streams download but
 * never play, and fMP4 streams break when declared as TS.
 */
data class HlsSegmentFormats(val audio: String, val video: String) {

    companion object {
        /** What most hosters serve, used when the playlists can't be read. */
        val MPEG_TS = HlsSegmentFormats(HlsSegmentFormat.TS, HlsVideoSegmentFormat.MPEG2_TS)

        private val AUDIO_RENDITION = Regex("""^#EXT-X-MEDIA:.*TYPE=AUDIO""")
        private val URI_ATTRIBUTE = Regex("""URI="([^"]+)"""")

        /** Playlist of the separate audio track of a master playlist, null when audio is muxed in. */
        fun audioPlaylistUrl(masterPlaylist: String, baseUrl: HttpUrl): HttpUrl? =
            masterPlaylist.lineSequence()
                .map { it.trim() }
                .filter { AUDIO_RENDITION.containsMatchIn(it) }
                .firstNotNullOfOrNull { line ->
                    URI_ATTRIBUTE.find(line)?.groupValues?.get(1)?.let(baseUrl::resolve)
                }

        /**
         * Formats of a stream from its video media playlist and, when the audio is a separate
         * track, the audio media playlist.
         */
        fun detect(videoPlaylist: String, audioPlaylist: String?): HlsSegmentFormats {
            val videoContainer = container(videoPlaylist)
            val video = if (videoContainer == Container.FMP4) {
                HlsVideoSegmentFormat.FMP4
            } else {
                HlsVideoSegmentFormat.MPEG2_TS
            }
            val audioContainer = audioPlaylist?.let(::container) ?: videoContainer
            val audio = when (audioContainer) {
                Container.FMP4 -> HlsSegmentFormat.FMP4
                Container.AAC -> HlsSegmentFormat.AAC
                Container.MP3 -> HlsSegmentFormat.MP3
                Container.AC3 -> HlsSegmentFormat.AC3
                Container.E_AC3 -> HlsSegmentFormat.E_AC3
                Container.TS -> HlsSegmentFormat.TS
            }
            return HlsSegmentFormats(audio, video)
        }

        private enum class Container { TS, FMP4, AAC, MP3, AC3, E_AC3 }

        // An initialization segment only exists for fMP4. Without one the first segment's
        // extension decides; hosters often disguise TS segments as .jpg, .png or .html, so
        // anything unknown counts as TS.
        private fun container(mediaPlaylist: String): Container {
            if (mediaPlaylist.lineSequence().any { it.trim().startsWith("#EXT-X-MAP") }) return Container.FMP4
            val firstSegment = mediaPlaylist.lineSequence()
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
                ?: return Container.TS
            val extension = firstSegment.substringBefore('?').substringBefore('#')
                .substringAfterLast('/').substringAfterLast('.', "").lowercase()
            return when (extension) {
                "m4s", "mp4", "m4v", "m4a", "cmfv", "cmfa" -> Container.FMP4
                "aac" -> Container.AAC
                "mp3" -> Container.MP3
                "ac3" -> Container.AC3
                "ec3", "eac3" -> Container.E_AC3
                else -> Container.TS
            }
        }
    }
}
