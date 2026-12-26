package eu.kanade.tachiyomi.ui.reader.viewer.webgpu

import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.ReaderScaleType
import eu.kanade.tachiyomi.ui.reader.viewer.PagedSettings

data class WebGpuPagedSettings(
    val pagedSettings: PagedSettings,
    val animateTransitions: Boolean = true,
) {
    companion object {
        fun fromAppSettings(
            settings: AppSettings,
            scaleOverride: ReaderScaleType? = null,
            shiftDoublePage: Boolean = false,
        ): WebGpuPagedSettings = WebGpuPagedSettings(
            pagedSettings = PagedSettings.fromAppSettings(settings, scaleOverride, shiftDoublePage),
            animateTransitions = settings.readerAnimateTransitions,
        )
    }
}
