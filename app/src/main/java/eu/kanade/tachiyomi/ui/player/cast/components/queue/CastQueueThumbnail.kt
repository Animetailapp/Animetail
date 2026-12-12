package eu.kanade.tachiyomi.ui.player.cast.components.queue

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

/** The cover with a corner badge for the stage: a check, the playing mark or the place in line. */
@Composable
internal fun CastQueueThumbnail(imageUrl: String?, stage: CastQueueStage, number: Int?, failed: Boolean = false) {
    Box(modifier = Modifier.size(width = 48.dp, height = 68.dp)) {
        Surface(
            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            if (imageUrl == null) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Movie,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        StageBadge(stage, number, failed, Modifier.align(Alignment.BottomEnd).padding(2.dp))
    }
}

@Composable
private fun StageBadge(stage: CastQueueStage, number: Int?, failed: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier.size(22.dp).background(if (failed) colors.error else colors.primary, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        when {
            failed -> Icon(Icons.Default.PriorityHigh, null, Modifier.size(14.dp), tint = colors.onError)
            else -> StageMark(stage, number)
        }
    }
}

@Composable
private fun StageMark(stage: CastQueueStage, number: Int?) {
    val colors = MaterialTheme.colorScheme
    when (stage) {
        CastQueueStage.PLAYED -> Icon(Icons.Default.Check, null, Modifier.size(14.dp), tint = colors.onPrimary)

        CastQueueStage.REMOVED -> Icon(Icons.Default.Close, null, Modifier.size(14.dp), tint = colors.onPrimary)

        CastQueueStage.CURRENT -> Icon(Icons.Default.GraphicEq, null, Modifier.size(14.dp), tint = colors.onPrimary)

        CastQueueStage.UPCOMING -> Text(
            text = number?.toString().orEmpty(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onPrimary,
        )
    }
}
