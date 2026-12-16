package eu.kanade.tachiyomi.ui.download.library.data

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri

/** Reads the codecs, resolution and tracks of a downloaded video, or null if nothing could be read from it. */
internal fun readVideoMetadata(context: Context, uri: Uri, fileName: String): DownloadedVideoMetadata? {
    val extracted = readExtractorMetadata(context, uri)
    val retrieved = readRetrieverMetadata(context, uri)
    val matroska = if (fileName.endsWith(".mkv", ignoreCase = true)) {
        context.contentResolver.openInputStream(uri)?.let(::readMatroskaMetadata)
    } else {
        null
    }
    val subtitleCount = matroska?.subtitleTrackCount ?: extracted?.subtitleTrackCount.orZero()
    return (extracted ?: retrieved ?: matroska)
        ?.mergeFallback(retrieved, subtitleCount)
        ?.mergeFallback(matroska, subtitleCount)
        ?.takeIf { it.hasMediaInfo }
}

/** Reads the length of a downloaded video in milliseconds. */
internal fun readVideoDuration(context: Context, uri: Uri): Long? = runCatching {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(context, uri)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
    } finally {
        retriever.release()
    }
}.getOrNull()?.takeIf { it > 0 }

private fun readExtractorMetadata(context: Context, uri: Uri): DownloadedVideoMetadata? = runCatching {
    val extractor = MediaExtractor()
    try {
        extractor.setDataSource(context, uri, null)
        val tracks = (0 until extractor.trackCount).map(extractor::getTrackFormat)
        val videoTracks = tracks.filter {
            it.stringValue(MediaFormat.KEY_MIME)?.startsWith("video/") == true
        }
        val audioTracks = tracks.filter {
            it.stringValue(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
        }
        val subtitleTracks = tracks.filter { it.stringValue(MediaFormat.KEY_MIME).isSubtitleMime() }
        val video = videoTracks.firstOrNull()
        val audio = audioTracks.firstOrNull()
        DownloadedVideoMetadata(
            width = video?.intValue(MediaFormat.KEY_WIDTH),
            height = video?.intValue(MediaFormat.KEY_HEIGHT),
            videoMime = video?.stringValue(MediaFormat.KEY_MIME),
            videoBitrate = video?.intValue(MediaFormat.KEY_BIT_RATE),
            frameRate = video?.floatValue(MediaFormat.KEY_FRAME_RATE),
            audioMime = audio?.stringValue(MediaFormat.KEY_MIME),
            audioBitrate = audio?.intValue(MediaFormat.KEY_BIT_RATE),
            audioSampleRate = audio?.intValue(MediaFormat.KEY_SAMPLE_RATE),
            audioChannels = audio?.intValue(MediaFormat.KEY_CHANNEL_COUNT),
            videoTrackCount = videoTracks.size,
            audioTrackCount = audioTracks.size,
            subtitleTrackCount = subtitleTracks.size,
        )
    } finally {
        extractor.release()
    }
}.getOrNull()

private fun readRetrieverMetadata(context: Context, uri: Uri): DownloadedVideoMetadata? = runCatching {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(context, uri)
        DownloadedVideoMetadata(
            width = retriever.metadataInt(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH),
            height = retriever.metadataInt(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT),
            videoMime = null,
            videoBitrate = retriever.metadataInt(MediaMetadataRetriever.METADATA_KEY_BITRATE),
            frameRate = retriever.metadataFloat(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE),
            audioMime = null,
            audioBitrate = null,
            audioSampleRate = null,
            audioChannels = null,
            videoTrackCount = 0,
            audioTrackCount = 0,
            subtitleTrackCount = 0,
        )
    } finally {
        retriever.release()
    }
}.getOrNull()

internal data class DownloadedVideoMetadata(
    val width: Int?,
    val height: Int?,
    val videoMime: String?,
    val videoBitrate: Int?,
    val frameRate: Float?,
    val audioMime: String?,
    val audioBitrate: Int?,
    val audioSampleRate: Int?,
    val audioChannels: Int?,
    val videoTrackCount: Int,
    val audioTrackCount: Int,
    val subtitleTrackCount: Int,
) {
    val hasMediaInfo get() =
        width != null || height != null || videoMime != null || audioMime != null || videoBitrate != null ||
            frameRate != null || videoTrackCount > 0 || audioTrackCount > 0 || subtitleTrackCount > 0
}

private fun DownloadedVideoMetadata.mergeFallback(
    fallback: DownloadedVideoMetadata?,
    subtitleTrackCount: Int,
) = copy(
    width = width ?: fallback?.width,
    height = height ?: fallback?.height,
    videoMime = videoMime ?: fallback?.videoMime,
    videoBitrate = videoBitrate ?: fallback?.videoBitrate,
    frameRate = frameRate ?: fallback?.frameRate,
    audioMime = audioMime ?: fallback?.audioMime,
    audioBitrate = audioBitrate ?: fallback?.audioBitrate,
    audioSampleRate = audioSampleRate ?: fallback?.audioSampleRate,
    audioChannels = audioChannels ?: fallback?.audioChannels,
    videoTrackCount = maxOf(videoTrackCount, fallback?.videoTrackCount.orZero()),
    audioTrackCount = maxOf(audioTrackCount, fallback?.audioTrackCount.orZero()),
    subtitleTrackCount = subtitleTrackCount,
)

private fun MediaMetadataRetriever.metadataInt(key: Int): Int? =
    runCatching { extractMetadata(key)?.toIntOrNull()?.takeIf { it > 0 } }.getOrNull()

private fun MediaMetadataRetriever.metadataFloat(key: Int): Float? =
    runCatching { extractMetadata(key)?.toFloatOrNull()?.takeIf { it > 0f } }.getOrNull()

private fun Int?.orZero(): Int = this ?: 0

private fun MediaFormat.stringValue(key: String): String? = runCatching { getString(key) }.getOrNull()

private fun MediaFormat.intValue(key: String): Int? = runCatching { getInteger(key) }.getOrNull()?.takeIf { it > 0 }

private fun MediaFormat.floatValue(key: String): Float? =
    runCatching { getFloat(key) }.getOrNull()?.takeIf { it > 0f }
        ?: intValue(key)?.toFloat()

private fun String?.isSubtitleMime(): Boolean = this?.let {
    it.startsWith("text/") || it in setOf(
        "application/cea-608",
        "application/cea-708",
        "application/dvbsubs",
        "application/pgs",
        "application/vobsub",
        "application/x-ass",
        "application/x-ssa",
        "application/x-subrip",
        "application/ttml+xml",
        "application/x-quicktime-tx3g",
        "application/x-matroska",
        "text/x-ssa",
        "text/x-ass",
    )
} == true
