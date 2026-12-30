package eu.kanade.tachiyomi.ui.player.cast.components.volume

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun VolumeSlider(
    volume: Float,
    muted: Boolean,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val effective = if (muted) 0f else volume.coerceIn(0f, 1f)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onToggleMute) {
            Icon(
                imageVector = if (muted || volume <= 0f) {
                    Icons.AutoMirrored.Filled.VolumeOff
                } else {
                    Icons.AutoMirrored.Filled.VolumeUp
                },
                contentDescription = null,
            )
        }
        VolumeStepButton(
            icon = Icons.Default.Remove,
            description = "Volume down",
            onStep = { onVolumeChange((effective - 0.05f).coerceIn(0f, 1f)) },
        )
        Slider(
            value = effective,
            onValueChange = onVolumeChange,
            valueRange = 0f..1f,
            modifier = Modifier.weight(1f),
        )
        VolumeStepButton(
            icon = Icons.Default.Add,
            description = "Volume up",
            onStep = { onVolumeChange((effective + 0.05f).coerceIn(0f, 1f)) },
        )
        Text("${(effective * 100f).toInt()}%")
    }
}
