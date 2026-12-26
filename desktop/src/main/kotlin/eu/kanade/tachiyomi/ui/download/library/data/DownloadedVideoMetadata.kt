package eu.kanade.tachiyomi.ui.download.library.data

/**
 * Pure JVM video track metadata matching Android's `ui.download.library.data.DownloadedVideoMetadata`.
 */
data class DownloadedVideoMetadata(
    val width: Int? = null,
    val height: Int? = null,
    val videoMime: String? = null,
    val videoBitrate: Long? = null,
    val frameRate: Float? = null,
    val audioMime: String? = null,
    val audioBitrate: Long? = null,
    val audioSampleRate: Int? = null,
    val audioChannels: Int? = null,
    val videoTrackCount: Int = 0,
    val audioTrackCount: Int = 0,
    val subtitleTrackCount: Int = 0,
)
