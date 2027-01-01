package eu.kanade.presentation.download.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.CastPlaybackStatus
import com.animetail.desktop.player.CastSessionManager
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.SkipNext
import mihon.icons.materialsymbols.rounded.SkipPrevious
import mihon.icons.materialsymbols.roundedfilled.Pause

/**
 * 1:1 desktop port of Android's `DownloadsCastMiniPlayer`, wired directly to [CastSessionManager].
 */
@Composable
fun DownloadsCastMiniPlayer(
    onOpenCastSheet: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val castState by CastSessionManager.state.collectAsState()
    if (castState.status == CastPlaybackStatus.DISCONNECTED || castState.connectedDevice == null) {
        return
    }
    val isPlaying = castState.status == CastPlaybackStatus.PLAYING
    val currentTitle = castState.currentItem?.title ?: castState.connectedDevice?.name.orEmpty()
    val progress = if (castState.durationSeconds > 0.0) {
        (castState.positionSeconds / castState.durationSeconds).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onOpenCastSheet),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.CastConnected,
                    contentDescription = stringRes("action_cast", "Cast"),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    castState.connectedDevice?.name?.let { deviceName ->
                        Text(
                            text = deviceName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = { CastSessionManager.previous() },
                    enabled = castState.currentIndex > 0,
                ) {
                    Icon(MaterialSymbols.Rounded.SkipPrevious, contentDescription = null)
                }
                IconButton(onClick = { CastSessionManager.togglePlayPause() }) {
                    Icon(
                        imageVector = if (isPlaying) MaterialSymbols.RoundedFilled.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                    )
                }
                IconButton(
                    onClick = { CastSessionManager.next() },
                    enabled = castState.currentIndex in 0 until castState.queue.lastIndex,
                ) {
                    Icon(MaterialSymbols.Rounded.SkipNext, contentDescription = null)
                }
                IconButton(onClick = { CastSessionManager.disconnect() }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringRes("action_close", "Disconnect"),
                    )
                }
            }
        }
    }
}
