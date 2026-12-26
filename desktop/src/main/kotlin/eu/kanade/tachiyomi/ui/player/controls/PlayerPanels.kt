package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.ui.player.Panels
import eu.kanade.tachiyomi.ui.player.controls.components.panels.AudioDelayPanel
import eu.kanade.tachiyomi.ui.player.controls.components.panels.SubtitleDelayPanel

@Composable
fun PlayerPanels(
    panelShown: Panels,
    audioDelayMs: Int,
    subDelayMs: Int,
    onAudioDelayChange: (Int) -> Unit,
    onSubDelayChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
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
        else -> Unit
    }
}
