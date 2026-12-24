package eu.kanade.presentation.history.components.hero

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import coil3.compose.AsyncImage
import eu.kanade.domain.history.ContinueCardShape
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.history.components.progressText
import eu.kanade.presentation.history.components.supportingLine
import eu.kanade.presentation.history.continueActionLabel
import eu.kanade.presentation.history.numberLabel
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

// Covers the lower half, where the text sits; it stays fairly dark higher up for a tall title on a short card.
private val InfoShade = Brush.verticalGradient(
    0f to Color.Transparent,
    0.5f to Color.Black.copy(alpha = 0.15f),
    0.72f to Color.Black.copy(alpha = 0.6f),
    1f to Color.Black.copy(alpha = 0.85f),
)

/**
 * One unfinished title with its title, position and resume button: a large sharp cover with the info over it, or in
 * a [ContinueCardShape.Wide] card the cover beside the info. [onClick] resumes the centered card and brings a neighbor
 * to the center.
 */
@Composable
fun ContinueCard(
    entry: HistoryEntry,
    media: HistoryMedia,
    shape: ContinueCardShape,
    isCentered: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val position = supportingLine(media.numberLabel(entry), media.progressText(entry))
    val resumeLabel = media.continueActionLabel()
    val description = listOf(entry.title, position, entry.sourceName).filter(String::isNotEmpty).joinToString()
    val frame = modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        .combinedClickable(
            onClickLabel = if (isCentered) resumeLabel else null,
            onClick = onClick,
            onLongClickLabel = stringResource(MR.strings.action_menu),
            onLongClick = onLongClick,
        )
        .semantics(mergeDescendants = true) { contentDescription = description }
    when (shape) {
        ContinueCardShape.Poster -> Box(frame) {
            AsyncImage(
                model = entry.coverData,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxSize().background(InfoShade))
            ContinueCardInfo(
                title = entry.title,
                position = position,
                progress = entry.progress?.fraction,
                resumeLabel = resumeLabel,
                onResume = onClick,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        ContinueCardShape.Wide -> ContinueCardWide(
            entry = entry,
            position = position,
            resumeLabel = resumeLabel,
            onResume = onClick,
            modifier = frame,
        )
    }
}
