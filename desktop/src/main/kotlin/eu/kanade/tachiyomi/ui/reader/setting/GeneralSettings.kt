package eu.kanade.tachiyomi.ui.reader.setting

import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.ReaderBackground

data class GeneralSettings(
    val background: ReaderBackground,
    val showPageNumber: Boolean,
    val animateTransitions: Boolean,
    val showTransitions: Boolean,
    val invertTapZones: Boolean,
    val autoScrollSpeed: Float,
) {
    companion object {
        fun fromAppSettings(settings: AppSettings): GeneralSettings = GeneralSettings(
            background = settings.readerBackground,
            showPageNumber = settings.readerShowPageNumber,
            animateTransitions = settings.readerAnimateTransitions,
            showTransitions = settings.readerShowTransitions,
            invertTapZones = settings.readerInvertTapZones,
            autoScrollSpeed = settings.readerAutoScrollSpeed,
        )
    }
}
