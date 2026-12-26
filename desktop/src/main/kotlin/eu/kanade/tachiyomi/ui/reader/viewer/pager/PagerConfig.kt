package eu.kanade.tachiyomi.ui.reader.viewer.pager

import com.animetail.desktop.core.AppSettings
import eu.kanade.tachiyomi.ui.reader.viewer.ViewerConfig

data class PagerConfig(
    val viewerConfig: ViewerConfig,
    val isRtl: Boolean = false,
    val isVertical: Boolean = false,
    val isDoublePage: Boolean = false,
    val invertDoublePage: Boolean = false,
    val cropBorders: Boolean = false,
) {
    companion object {
        fun fromAppSettings(
            settings: AppSettings,
            isRtl: Boolean = false,
            isVertical: Boolean = false,
            isDoublePage: Boolean = false,
        ): PagerConfig = PagerConfig(
            viewerConfig = ViewerConfig.fromAppSettings(settings),
            isRtl = isRtl,
            isVertical = isVertical,
            isDoublePage = isDoublePage,
            invertDoublePage = settings.readerInvertDoublePage,
            cropBorders = settings.readerCropBorders,
        )
    }
}
