package eu.kanade.tachiyomi.ui.player

import com.animetail.desktop.core.PlayerAspectMode
import eu.kanade.tachiyomi.ui.player.utils.PlayerWindowLayout
import eu.kanade.tachiyomi.ui.player.utils.VideoAspectMpv
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pure JVM window layout/aspect observer matching Android's `PlayerWindowLayoutObserver`.
 */
class PlayerWindowLayoutObserver {
    data class LayoutMetrics(
        val widthPx: Int = 1280,
        val heightPx: Int = 720,
        val isFullscreen: Boolean = false,
        val isPictureInPicture: Boolean = false,
    ) {
        val aspectRatio: Double
            get() = if (heightPx > 0) widthPx.toDouble() / heightPx.toDouble() else 16.0 / 9.0
    }

    private val _metrics = MutableStateFlow(LayoutMetrics())
    val metrics: StateFlow<LayoutMetrics> = _metrics.asStateFlow()

    fun aspectPropertiesFor(aspect: PlayerAspectMode): Map<String, String> =
        VideoAspectMpv.propertiesFor(aspect, _metrics.value.aspectRatio)

    fun windowLayout(): PlayerWindowLayout = PlayerWindowLayout.Full

    fun update(widthPx: Int, heightPx: Int, isFullscreen: Boolean = false, isPip: Boolean = false) {
        _metrics.value = LayoutMetrics(
            widthPx = widthPx.coerceAtLeast(1),
            heightPx = heightPx.coerceAtLeast(1),
            isFullscreen = isFullscreen,
            isPictureInPicture = isPip,
        )
    }
}
