package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.SubtitleStyleSettings
import com.animetail.desktop.player.VideoFilterSettings
import eu.kanade.tachiyomi.ui.player.Panels
import eu.kanade.tachiyomi.ui.player.controls.components.panels.AudioDelayPanel
import eu.kanade.tachiyomi.ui.player.controls.components.panels.FilterSlider
import eu.kanade.tachiyomi.ui.player.controls.components.panels.SubtitleDelayPanel
import eu.kanade.tachiyomi.ui.player.controls.components.panels.SubtitleStyleSection

/**
 * 1:1 desktop port of Android's `PlayerPanels` dispatcher covering every [Panels] mode.
 */
@Composable
fun PlayerPanels(
    panelShown: Panels,
    audioDelayMs: Int,
    subDelayMs: Int,
    onAudioDelayChange: (Int) -> Unit,
    onSubDelayChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subStyle: SubtitleStyleSettings = SubtitleStyleSettings(),
    subFont: String = "",
    subMarginY: Int = 22,
    onSubStyleChange: (SubtitleStyleSettings) -> Unit = {},
    onSubFontChange: (String) -> Unit = {},
    onSubMarginYChange: (Int) -> Unit = {},
    videoFilters: VideoFilterSettings = VideoFilterSettings(),
    onVideoFiltersChange: (VideoFilterSettings) -> Unit = {},
    onBrightnessChange: (Int) -> Unit = {},
) {
    when (panelShown) {
        Panels.AudioDelay -> AudioDelayPanel(
            delayMs = audioDelayMs,
            onDelayChange = onAudioDelayChange,
            modifier = modifier,
        )

        Panels.SubtitleDelay -> SubtitleDelayPanel(
            delayMs = subDelayMs,
            onDelayChange = onSubDelayChange,
            modifier = modifier,
        )

        Panels.SubtitleSettings -> SubtitleStyleSection(
            subStyle = subStyle,
            subFont = subFont,
            subMarginY = subMarginY,
            onChange = onSubStyleChange,
            onFontChange = onSubFontChange,
            onMarginYChange = onSubMarginYChange,
        )

        Panels.VideoFilters -> Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FilterSlider(stringRes("player_sheets_filters_brightness", "Brightness"), videoFilters.brightness) { v ->
                onBrightnessChange(v)
                onVideoFiltersChange(videoFilters.copy(brightness = v))
            }
            FilterSlider(stringRes("player_sheets_filters_contrast", "Contrast"), videoFilters.contrast) { v ->
                onVideoFiltersChange(videoFilters.copy(contrast = v))
            }
            FilterSlider(stringRes("player_sheets_filters_Saturation", "Saturation"), videoFilters.saturation) { v ->
                onVideoFiltersChange(videoFilters.copy(saturation = v))
            }
            FilterSlider(stringRes("player_sheets_filters_gamma", "Gamma"), videoFilters.gamma) { v ->
                onVideoFiltersChange(videoFilters.copy(gamma = v))
            }
            FilterSlider(stringRes("player_sheets_filters_hue", "Hue"), videoFilters.hue) { v ->
                onVideoFiltersChange(videoFilters.copy(hue = v))
            }
        }

        Panels.None -> Unit
    }
}
