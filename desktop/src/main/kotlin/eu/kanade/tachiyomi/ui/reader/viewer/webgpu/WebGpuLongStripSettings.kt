package eu.kanade.tachiyomi.ui.reader.viewer.webgpu

import com.animetail.desktop.core.AppSettings
import eu.kanade.tachiyomi.ui.reader.viewer.webtoon.SimpleLongStripSettings

data class WebGpuLongStripSettings(
    val stripSettings: SimpleLongStripSettings,
    val animateTransitions: Boolean = true,
) {
    companion object {
        fun fromAppSettings(settings: AppSettings): WebGpuLongStripSettings = WebGpuLongStripSettings(
            stripSettings = SimpleLongStripSettings.fromAppSettings(settings),
            animateTransitions = settings.readerAnimateTransitions,
        )
    }
}
