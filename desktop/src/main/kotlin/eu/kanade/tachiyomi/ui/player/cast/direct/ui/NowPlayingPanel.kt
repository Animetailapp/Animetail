package eu.kanade.tachiyomi.ui.player.cast.direct.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.animetail.desktop.player.CastPlaybackStatus
import eu.kanade.tachiyomi.ui.player.PlayerUtils

@Composable
fun NowPlayingPanel(
    title: String,
    subtitle: String?,
    imageUrl: String?,
    status: CastPlaybackStatus,
    positionSeconds: Double,
    durationSeconds: Double,
    onSeek: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NowPlayingArtwork(imageUrl = imageUrl)
        CastStatusPill(status = status)
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val maxVal = durationSeconds.coerceAtLeast(1.0).toFloat()
        Slider(
            value = positionSeconds.toFloat().coerceIn(0f, maxVal),
            onValueChange = { onSeek(it.toDouble()) },
            valueRange = 0f..maxVal,
            enabled = durationSeconds > 0.0,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(PlayerUtils.prettyTime(positionSeconds.toInt()), style = MaterialTheme.typography.labelSmall)
            Text(PlayerUtils.prettyTime(durationSeconds.toInt()), style = MaterialTheme.typography.labelSmall)
        }
    }
}
