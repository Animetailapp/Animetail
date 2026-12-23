package eu.kanade.tachiyomi.data.download.anime

import tachiyomi.domain.download.service.DownloadAudioFormat
import tachiyomi.domain.download.service.DownloadContainer
import tachiyomi.domain.download.service.DownloadConversionPreset
import tachiyomi.domain.download.service.DownloadConversionQuality
import tachiyomi.domain.download.service.DownloadVideoCodec

/** What a finished download is converted to. */
internal data class ConversionTarget(
    val container: DownloadContainer,
    val videoCodec: DownloadVideoCodec,
    /** Highest height kept (width for a vertical video), null for the video's own. */
    val maxHeight: Int? = null,
    val quality: DownloadConversionQuality = DownloadConversionQuality.BALANCED,
    val audio: DownloadAudioFormat = DownloadAudioFormat.ORIGINAL,
    /** Re-encodes the video only when this device can't decode it. */
    val onlyUndecodable: Boolean = false,
) {
    companion object {
        /** The target of [preset], or [custom] for [DownloadConversionPreset.CUSTOM]. */
        fun of(preset: DownloadConversionPreset, custom: ConversionTarget): ConversionTarget = when (preset) {
            DownloadConversionPreset.AUTOMATIC -> ConversionTarget(
                DownloadContainer.MKV,
                DownloadVideoCodec.H264,
                onlyUndecodable = true,
            )

            DownloadConversionPreset.BALANCED -> ConversionTarget(DownloadContainer.MKV, DownloadVideoCodec.H265)

            DownloadConversionPreset.COMPATIBLE -> ConversionTarget(
                DownloadContainer.MP4,
                DownloadVideoCodec.H264,
                audio = DownloadAudioFormat.AAC,
            )

            DownloadConversionPreset.SPACE_SAVER -> ConversionTarget(
                DownloadContainer.MKV,
                DownloadVideoCodec.H265,
                maxHeight = 720,
                quality = DownloadConversionQuality.SMALL,
            )

            DownloadConversionPreset.CUSTOM -> custom
        }
    }
}
