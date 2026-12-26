package eu.kanade.tachiyomi.ui.reader.viewer.webtoon

import com.animetail.desktop.core.AppSettings

data class SimpleLongStripSettings(
    val sidePaddingPercent: Int,
    val cropBorders: Boolean,
    val splitTallImages: Boolean,
    val disableZoomOut: Boolean,
    val autoScrollSpeed: Float,
) {
    companion object {
        fun fromAppSettings(settings: AppSettings): SimpleLongStripSettings = SimpleLongStripSettings(
            sidePaddingPercent = settings.readerWebtoonSidePadding.coerceIn(0, 25),
            cropBorders = settings.readerCropBorders,
            splitTallImages = settings.readerSplitTallImages,
            disableZoomOut = settings.readerWebtoonDisableZoomOut,
            autoScrollSpeed = settings.readerAutoScrollSpeed.coerceIn(0.5f, 10f),
        )
    }
}
