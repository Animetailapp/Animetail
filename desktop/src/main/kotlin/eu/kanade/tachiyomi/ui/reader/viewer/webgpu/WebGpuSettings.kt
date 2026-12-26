package eu.kanade.tachiyomi.ui.reader.viewer.webgpu

import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.ReaderBackground

data class WebGpuSettings(
    val background: ReaderBackground,
    val grayscale: Boolean,
    val invertedColors: Boolean,
    val customBrightness: Int,
    val colorFilterEnabled: Boolean,
) {
    companion object {
        fun fromAppSettings(settings: AppSettings): WebGpuSettings = WebGpuSettings(
            background = settings.readerBackground,
            grayscale = settings.readerGrayscale,
            invertedColors = settings.readerInvertedColors,
            customBrightness = settings.readerCustomBrightness,
            colorFilterEnabled = settings.readerColorFilterEnabled,
        )
    }
}
