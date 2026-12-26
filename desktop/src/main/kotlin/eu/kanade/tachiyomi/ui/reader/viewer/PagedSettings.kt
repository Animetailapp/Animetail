package eu.kanade.tachiyomi.ui.reader.viewer

import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.ReaderScaleType

data class PagedSettings(
    val scaleType: ReaderScaleType,
    val dualPageSplit: Boolean,
    val invertDoublePage: Boolean,
    val shiftDoublePage: Boolean,
    val landscapeZoom: Boolean,
    val zoomStart: String,
    val centerMargin: String,
) {
    companion object {
        fun fromAppSettings(
            settings: AppSettings,
            scaleOverride: ReaderScaleType? = null,
            shiftDoublePage: Boolean = false,
        ): PagedSettings = PagedSettings(
            scaleType = scaleOverride ?: settings.readerScaleType,
            dualPageSplit = settings.readerDualPageSplit,
            invertDoublePage = settings.readerInvertDoublePage,
            shiftDoublePage = shiftDoublePage,
            landscapeZoom = settings.readerLandscapeZoom,
            zoomStart = settings.readerZoomStart,
            centerMargin = settings.readerCenterMargin,
        )
    }
}
