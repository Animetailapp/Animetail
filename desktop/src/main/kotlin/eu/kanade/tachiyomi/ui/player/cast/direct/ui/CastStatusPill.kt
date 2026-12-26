package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.animetail.desktop.player.CastPlaybackStatus

@Composable
fun CastStatusPill(
    status: CastPlaybackStatus,
    modifier: Modifier = Modifier,
) {
    val label = when (status) {
        CastPlaybackStatus.DISCONNECTED -> "Disconnected"
        CastPlaybackStatus.CONNECTING -> "Connecting"
        CastPlaybackStatus.NOTHING_LOADED -> "Idle"
        CastPlaybackStatus.LOADING -> "Loading"
        CastPlaybackStatus.PLAYING -> "Playing"
        CastPlaybackStatus.PAUSED -> "Paused"
        CastPlaybackStatus.BUFFERING -> "Buffering"
        CastPlaybackStatus.FINISHED -> "Finished"
        CastPlaybackStatus.FAILED -> "Failed"
    }
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
