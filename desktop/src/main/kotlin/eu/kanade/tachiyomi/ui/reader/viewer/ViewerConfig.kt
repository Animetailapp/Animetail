package eu.kanade.tachiyomi.ui.reader.viewer

import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.TappingInvertMode

data class ViewerConfig(
    val tappingEnabled: Boolean = true,
    val tappingInverted: TappingInvertMode = TappingInvertMode.NONE,
    val navigateToPan: Boolean = true,
    val pageTransitions: Boolean = true,
    val doubleTapAnimDuration: Int = 240,
    val preloadAmount: Int = 4,
    val alwaysShowChapterTransition: Boolean = true,
) {
    companion object {
        fun fromAppSettings(settings: AppSettings): ViewerConfig = ViewerConfig(
            tappingEnabled = settings.readerTapZoneMode != "DISABLED",
            tappingInverted = settings.readerTapInvertMode,
            pageTransitions = settings.readerAnimateTransitions,
            doubleTapAnimDuration = when (settings.readerDoubleTapAnimSpeed) {
                0 -> 0
                2 -> 120
                else -> 240
            },
            preloadAmount = settings.readerPagePreloadAmount.coerceIn(0, 12),
            alwaysShowChapterTransition = settings.readerShowTransitions,
        )
    }
}
