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
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.CastPlaybackStatus

@Composable
fun CastStatusPill(
    status: CastPlaybackStatus,
    modifier: Modifier = Modifier,
) {
    val label = when (status) {
        CastPlaybackStatus.DISCONNECTED -> stringRes("desktop_cast_status_disconnected", "Disconnected")
        CastPlaybackStatus.CONNECTING -> stringRes("cast_status_connecting", "Connecting…")
        CastPlaybackStatus.NOTHING_LOADED -> stringRes("cast_status_nothing_loaded", "Nothing is playing")
        CastPlaybackStatus.LOADING -> stringRes("cast_status_loading", "Loading the video…")
        CastPlaybackStatus.PLAYING -> stringRes("cast_status_playing", "Playing")
        CastPlaybackStatus.PAUSED -> stringRes("cast_status_paused", "Paused")
        CastPlaybackStatus.BUFFERING -> stringRes("cast_status_buffering", "Buffering…")
        CastPlaybackStatus.FINISHED -> stringRes("cast_status_finished", "Finished")
        CastPlaybackStatus.FAILED -> stringRes("cast_status_failed", "The TV couldn't play this video")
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
