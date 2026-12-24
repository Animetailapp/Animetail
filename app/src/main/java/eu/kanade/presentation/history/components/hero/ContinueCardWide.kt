package eu.kanade.presentation.history.components.hero

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import eu.kanade.domain.history.HistoryEntry

// The cover fills the card behind the info too, dark enough for the light text on any art.
private val BehindInfoDim = Color.Black.copy(alpha = 0.62f)

/** Landscape [ContinueCard]: the sharp cover on the left and the info beside it, over the same cover dimmed. */
@Composable
internal fun ContinueCardWide(
    entry: HistoryEntry,
    position: String,
    resumeLabel: String,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        AsyncImage(
            model = entry.coverData,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(BehindInfoDim))
        Row(Modifier.fillMaxSize()) {
            AsyncImage(
                model = entry.coverData,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxHeight().aspectRatio(2f / 3f),
            )
            ContinueCardInfo(
                title = entry.title,
                position = position,
                progress = entry.progress?.fraction,
                resumeLabel = resumeLabel,
                onResume = onResume,
                titleMaxLines = 1,
                modifier = Modifier.weight(1f).align(Alignment.Bottom),
            )
        }
    }
}
