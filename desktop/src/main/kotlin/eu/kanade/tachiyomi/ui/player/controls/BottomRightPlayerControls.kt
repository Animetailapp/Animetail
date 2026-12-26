package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.i18n.stringRes
import java.util.Locale

/**
 * 1:1 desktop port of Android's `BottomRightPlayerControls`.
 */
@Composable
fun BottomRightPlayerControls(
    aspectLabel: String,
    speed: Double,
    volume: Int,
    maxVolume: Int,
    muted: Boolean,
    showVolumePercent: Boolean,
    onCycleAspect: () -> Unit,
    onOpenSpeed: () -> Unit,
    onToggleMute: () -> Unit,
    onVolumeChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OutlinedButton(onClick = onCycleAspect) {
            Icon(Icons.Default.AspectRatio, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(aspectLabel, fontSize = 11.sp)
        }
        OutlinedButton(onClick = onOpenSpeed) {
            Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("${String.format(Locale.US, "%.2f", speed).trimEnd('0').trimEnd('.')}x", fontSize = 11.sp)
        }
        IconButton(onClick = onToggleMute) {
            Icon(
                if (muted || volume == 0) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = stringRes("pref_player_audio", "Audio"),
                tint = Color.White,
            )
        }
        val cap = maxVolume.coerceIn(100, 300).toFloat()
        Slider(
            value = volume.toFloat().coerceIn(0f, cap),
            onValueChange = { onVolumeChange(it.toInt()) },
            valueRange = 0f..cap,
            modifier = Modifier.width(105.dp),
        )
        if (showVolumePercent) {
            Text(
                text = "$volume%",
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.75f),
                modifier = Modifier.width(36.dp),
            )
        }
    }
}
