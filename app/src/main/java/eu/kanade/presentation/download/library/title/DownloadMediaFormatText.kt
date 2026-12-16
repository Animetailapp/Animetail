package eu.kanade.presentation.download.library.title

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import eu.kanade.tachiyomi.ui.download.library.domain.AudioLayout
import eu.kanade.tachiyomi.ui.download.library.domain.BitrateUnit
import eu.kanade.tachiyomi.ui.download.library.domain.VideoQuality
import eu.kanade.tachiyomi.ui.download.library.domain.audioLayout
import eu.kanade.tachiyomi.ui.download.library.domain.mediaBitrate
import eu.kanade.tachiyomi.ui.download.library.domain.sampleRateKilohertz
import eu.kanade.tachiyomi.ui.download.library.domain.videoQuality
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import java.text.NumberFormat

@Composable
internal fun videoQualityText(height: Int): String = when (val quality = videoQuality(height)) {
    VideoQuality.UltraHd4k -> stringResource(TLMR.strings.downloads_quality_4k)

    is VideoQuality.Progressive ->
        stringResource(TLMR.strings.downloads_quality_progressive, quality.height.toString())
}

@Composable
internal fun mediaBitrateText(bitsPerSecond: Int): String {
    val bitrate = mediaBitrate(bitsPerSecond)
    val number = decimalText(bitrate.value, maximumFractionDigits = 1)
    return when (bitrate.unit) {
        BitrateUnit.MegabitsPerSecond -> stringResource(TLMR.strings.downloads_bitrate_mbps, number)
        BitrateUnit.KilobitsPerSecond -> stringResource(TLMR.strings.downloads_bitrate_kbps, number)
    }
}

@Composable
internal fun frameRateText(frameRate: Float): String =
    stringResource(TLMR.strings.downloads_frame_rate, decimalText(frameRate.toDouble(), maximumFractionDigits = 2))

@Composable
internal fun sampleRateText(sampleRate: Int): String = stringResource(
    TLMR.strings.downloads_sample_rate_khz,
    decimalText(sampleRateKilohertz(sampleRate), maximumFractionDigits = 1),
)

@Composable
internal fun audioChannelsText(channels: Int): String {
    val layout = when (audioLayout(channels)) {
        AudioLayout.Mono -> stringResource(TLMR.strings.downloads_audio_mono)
        AudioLayout.Stereo -> stringResource(TLMR.strings.downloads_audio_stereo)
        AudioLayout.Surround -> stringResource(TLMR.strings.downloads_audio_surround)
    }
    return stringResource(TLMR.strings.downloads_audio_channels_value, channels, layout)
}

private fun decimalText(value: Double, maximumFractionDigits: Int): String =
    NumberFormat.getNumberInstance().apply { this.maximumFractionDigits = maximumFractionDigits }.format(value)
