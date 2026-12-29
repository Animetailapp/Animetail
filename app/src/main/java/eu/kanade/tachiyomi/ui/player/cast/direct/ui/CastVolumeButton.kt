package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.cast.components.volume.CastVolumeSheet
import eu.kanade.tachiyomi.ui.player.cast.components.volume.volumeIcon
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.math.roundToInt

/** The TV's volume at a glance; tapping it opens the volume sheet. */
@Composable
internal fun CastVolumeButton(
    volume: Float,
    muted: Boolean,
    deviceName: String,
    onVolumeChanged: (Float) -> Unit,
    onMuteChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var showSheet by remember { mutableStateOf(false) }
    FilledTonalButton(onClick = { showSheet = true }, enabled = enabled, modifier = modifier) {
        Icon(volumeIcon(volume, muted), contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (muted) stringResource(TLMR.strings.cast_muted) else "${(volume * 100).roundToInt()}%")
    }
    if (showSheet && enabled) {
        CastVolumeSheet(
            deviceName = deviceName,
            volume = volume,
            muted = muted,
            onVolumeChange = onVolumeChanged,
            onMuteChange = onMuteChanged,
            onDismiss = { showSheet = false },
        )
    }
}
