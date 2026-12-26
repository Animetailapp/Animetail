package eu.kanade.tachiyomi.ui.reader.viewer.webgpu

import com.animetail.desktop.core.AppSettings

data class WebGpuViewerSettings(
    val general: WebGpuSettings,
    val paged: WebGpuPagedSettings,
    val longStrip: WebGpuLongStripSettings,
) {
    companion object {
        fun fromAppSettings(settings: AppSettings): WebGpuViewerSettings = WebGpuViewerSettings(
            general = WebGpuSettings.fromAppSettings(settings),
            paged = WebGpuPagedSettings.fromAppSettings(settings),
            longStrip = WebGpuLongStripSettings.fromAppSettings(settings),
        )
    }
}
