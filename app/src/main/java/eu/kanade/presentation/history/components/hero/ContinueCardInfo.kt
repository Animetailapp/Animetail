package eu.kanade.presentation.history.components.hero

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.history.components.HistoryProgressBar

/** Title, position, progress and resume button at the bottom of a [ContinueCard], light on its dark fade. */
@Composable
fun ContinueCardInfo(
    title: String,
    position: String,
    progress: Float?,
    resumeLabel: String,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
    titleMaxLines: Int = 2,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
    ) {
        Text(
            text = title,
            color = Color.White,
            maxLines = titleMaxLines,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = position,
            modifier = Modifier.padding(top = 4.dp),
            color = Color.White.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
        )
        progress?.let {
            HistoryProgressBar(
                fraction = it,
                modifier = Modifier.padding(top = 10.dp),
                trackColor = Color.White.copy(alpha = 0.3f),
            )
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = onResume) {
            Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(text = resumeLabel, modifier = Modifier.padding(start = 8.dp))
        }
    }
}
