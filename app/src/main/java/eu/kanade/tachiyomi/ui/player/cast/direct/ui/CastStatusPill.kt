package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** A short colored label with what the receiver is doing. */
@Composable
internal fun CastStatusPill(status: CastPlaybackStatus, modifier: Modifier = Modifier) {
    val (container, content) = status.colors()
    Surface(shape = CircleShape, color = container, contentColor = content, modifier = modifier) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val icon = status.icon
            if (icon == null) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = content)
            } else {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Text(text = stringResource(status.label), style = MaterialTheme.typography.labelLarge)
        }
    }
}

internal val CastPlaybackStatus.label: StringResource
    get() = when (this) {
        CastPlaybackStatus.DISCONNECTED -> TLMR.strings.cast_status_disconnected
        CastPlaybackStatus.CONNECTING -> TLMR.strings.cast_status_connecting
        CastPlaybackStatus.NOTHING_LOADED -> TLMR.strings.cast_status_nothing_loaded
        CastPlaybackStatus.LOADING -> TLMR.strings.cast_status_loading
        CastPlaybackStatus.BUFFERING -> TLMR.strings.cast_status_buffering
        CastPlaybackStatus.PLAYING -> TLMR.strings.cast_status_playing
        CastPlaybackStatus.PAUSED -> TLMR.strings.cast_status_paused
        CastPlaybackStatus.STOPPED -> TLMR.strings.cast_status_stopped
        CastPlaybackStatus.FINISHED -> TLMR.strings.cast_status_finished
        CastPlaybackStatus.FAILED -> TLMR.strings.cast_status_failed
    }

/** Null while the receiver is busy: the pill shows a spinner instead. */
private val CastPlaybackStatus.icon: ImageVector?
    get() = when (this) {
        CastPlaybackStatus.CONNECTING, CastPlaybackStatus.LOADING, CastPlaybackStatus.BUFFERING -> null
        CastPlaybackStatus.DISCONNECTED -> Icons.Default.LinkOff
        CastPlaybackStatus.NOTHING_LOADED -> Icons.Default.Tv
        CastPlaybackStatus.PLAYING -> Icons.Default.PlayArrow
        CastPlaybackStatus.PAUSED -> Icons.Default.Pause
        CastPlaybackStatus.STOPPED -> Icons.Default.Stop
        CastPlaybackStatus.FINISHED -> Icons.Default.CheckCircle
        CastPlaybackStatus.FAILED -> Icons.Default.ErrorOutline
    }

@Composable
private fun CastPlaybackStatus.colors(): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return when (this) {
        CastPlaybackStatus.PLAYING -> scheme.primaryContainer to scheme.onPrimaryContainer
        CastPlaybackStatus.DISCONNECTED, CastPlaybackStatus.FAILED -> scheme.errorContainer to scheme.onErrorContainer
        CastPlaybackStatus.FINISHED -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        else -> scheme.surfaceVariant to scheme.onSurfaceVariant
    }
}
