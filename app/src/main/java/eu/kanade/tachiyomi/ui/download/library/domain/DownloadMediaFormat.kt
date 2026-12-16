package eu.kanade.tachiyomi.ui.download.library.domain

/** Resolution class of a video, named after its height. */
internal sealed interface VideoQuality {
    data object UltraHd4k : VideoQuality
    data class Progressive(val height: Int) : VideoQuality
}

internal fun videoQuality(height: Int): VideoQuality = when {
    height >= 2160 -> VideoQuality.UltraHd4k
    height >= 1440 -> VideoQuality.Progressive(1440)
    height >= 1080 -> VideoQuality.Progressive(1080)
    height >= 720 -> VideoQuality.Progressive(720)
    height >= 480 -> VideoQuality.Progressive(480)
    else -> VideoQuality.Progressive(height)
}

internal enum class BitrateUnit { MegabitsPerSecond, KilobitsPerSecond }

internal data class MediaBitrate(val value: Double, val unit: BitrateUnit)

/** Expresses the bitrate in megabits from 1 Mb/s up and in kilobits below. */
internal fun mediaBitrate(bitsPerSecond: Int): MediaBitrate = if (bitsPerSecond >= 1_000_000) {
    MediaBitrate(bitsPerSecond / 1_000_000.0, BitrateUnit.MegabitsPerSecond)
} else {
    MediaBitrate(bitsPerSecond / 1_000.0, BitrateUnit.KilobitsPerSecond)
}

internal fun sampleRateKilohertz(sampleRate: Int): Double = sampleRate / 1000.0

internal enum class AudioLayout { Mono, Stereo, Surround }

internal fun audioLayout(channels: Int): AudioLayout = when (channels) {
    1 -> AudioLayout.Mono
    2 -> AudioLayout.Stereo
    else -> AudioLayout.Surround
}

/** Codec names are the same in every language, so they aren't strings. */
internal fun mediaCodecName(mime: String): String = when (mime.lowercase()) {
    "video/avc" -> "H.264 / AVC"
    "video/hevc" -> "H.265 / HEVC"
    "video/av01" -> "AV1"
    "video/x-vnd.on2.vp9", "video/vp9" -> "VP9"
    "video/x-vnd.on2.vp8", "video/vp8" -> "VP8"
    "audio/mp4a-latm" -> "AAC"
    "audio/opus" -> "Opus"
    "audio/flac" -> "FLAC"
    "audio/vorbis" -> "Vorbis"
    else -> mime.substringAfter('/')
}
