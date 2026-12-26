package eu.kanade.tachiyomi.ui.reader.viewer

import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.ReaderScaleType

data class ViewerSettings(
    val scaleType: ReaderScaleType,
    val cropBorders: Boolean,
    val splitTallImages: Boolean,
    val grayscale: Boolean,
    val invertedColors: Boolean,
    val customBrightness: Int,
) {
    companion object {
        fun fromAppSettings(settings: AppSettings, scaleOverride: ReaderScaleType? = null): ViewerSettings =
            ViewerSettings(
                scaleType = scaleOverride ?: settings.readerScaleType,
                cropBorders = settings.readerCropBorders,
                splitTallImages = settings.readerSplitTallImages,
                grayscale = settings.readerGrayscale,
                invertedColors = settings.readerInvertedColors,
                customBrightness = settings.readerCustomBrightness,
            )
    }
}
