package eu.kanade.tachiyomi.ui.player.cast.components.google

import androidx.compose.runtime.Composable
import eu.kanade.tachiyomi.ui.player.cast.components.volume.CastVolumeSheet

@Composable
fun GoogleCastVolumeSheet(
    deviceName: String,
    volume: Float,
    muted: Boolean,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onDismiss: () -> Unit,
) {
    CastVolumeSheet(
        deviceName = deviceName,
        volume = volume,
        muted = muted,
        onVolumeChange = onVolumeChange,
        onToggleMute = onToggleMute,
        onDismiss = onDismiss,
    )
}
