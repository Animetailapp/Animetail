package eu.kanade.tachiyomi.ui.player.cast

import okhttp3.HttpUrl

/**
 * 1:1 desktop port of Android's `HlsSegmentFormats`.
 */
data class HlsSegmentFormats(val audio: String, val video: String) {
    companion object {
        const val AUDIO_TS = "TS"
        const val AUDIO_FMP4 = "FMP4"
        const val AUDIO_AAC = "AAC"
        const val AUDIO_MP3 = "MP3"
        const val AUDIO_AC3 = "AC3"
        const val AUDIO_E_AC3 = "E_AC3"

        const val VIDEO_MPEG2_TS = "MPEG2_TS"
        const val VIDEO_FMP4 = "FMP4"

        /** Default format used when playlists cannot be read. */
        val MPEG_TS = HlsSegmentFormats(AUDIO_TS, VIDEO_MPEG2_TS)

        private val AUDIO_RENDITION = Regex("""^#EXT-X-MEDIA:.*TYPE=AUDIO""")
        private val URI_ATTRIBUTE = Regex("""URI="([^"]+)"""")

        fun audioPlaylistUrl(masterPlaylist: String, baseUrl: HttpUrl): HttpUrl? =
            masterPlaylist.lineSequence()
                .map { it.trim() }
                .filter { AUDIO_RENDITION.containsMatchIn(it) }
                .firstNotNullOfOrNull { line ->
                    URI_ATTRIBUTE.find(line)?.groupValues?.get(1)?.let(baseUrl::resolve)
                }

        fun detect(videoPlaylist: String, audioPlaylist: String?): HlsSegmentFormats {
            val videoContainer = container(videoPlaylist)
            val video = if (videoContainer == Container.FMP4) VIDEO_FMP4 else VIDEO_MPEG2_TS
            val audioContainer = audioPlaylist?.let(::container) ?: videoContainer
            val audio = when (audioContainer) {
                Container.FMP4 -> AUDIO_FMP4
                Container.AAC -> AUDIO_AAC
                Container.MP3 -> AUDIO_MP3
                Container.AC3 -> AUDIO_AC3
                Container.E_AC3 -> AUDIO_E_AC3
                Container.TS -> AUDIO_TS
            }
            return HlsSegmentFormats(audio, video)
        }

        private enum class Container { TS, FMP4, AAC, MP3, AC3, E_AC3 }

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
