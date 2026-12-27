package mihon.feature.upcoming.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.presentation.components.timeText
import eu.kanade.presentation.updates.components.CompactRowDesign
import eu.kanade.presentation.updates.components.CompactRowSurface
import kotlinx.datetime.LocalTime

/** Where a release stands among those of its day, which are joined into one block. */
data class DayPosition(val isFirst: Boolean, val isLast: Boolean)

/**
 * A release as one short row, like the compact updates.
 *
 * @param time exact release time, when known.
 * @param subtitle line under the title, when known.
 */
@Composable
fun UpcomingCompactRow(
    coverData: Any?,
    title: String,
    time: LocalTime?,
    subtitle: String?,
    genres: List<String>,
    dayPosition: DayPosition,
    design: CompactRowDesign,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CompactRowSurface(
        cover = coverData,
        design = design,
        shape = design.rowShape(dayPosition.isFirst, dayPosition.isLast),
        modifier = modifier.padding(horizontal = 16.dp, vertical = design.rowSpacing / 2),
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(
                    start = design.startPadding,
                    top = design.verticalPadding,
                    end = 18.dp,
                    bottom = design.verticalPadding,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(design.contentSpacing),
        ) {
            if (design.showCover) {
                AsyncImage(
                    model = coverData,
                    contentDescription = null,
                    modifier = Modifier
                        .size(width = design.coverWidth, height = design.coverHeight)
                        .clip(design.coverShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentScale = ContentScale.Crop,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(design.textSpacing)) {
                Text(
                    text = title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = design.titleStyle,
                    fontWeight = FontWeight.SemiBold,
                )
                ReleaseDetails(subtitle, genres.takeIf { design.showGenres }.orEmpty(), design.singleDetailLine)
            }
            if (time != null) {
                Text(
                    text = timeText(time),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun ReleaseDetails(subtitle: String?, genres: List<String>, singleLine: Boolean) {
    val genreText = genres.joinToString(" · ")
    if (singleLine) {
        DetailLine(listOfNotNull(subtitle, genreText.ifEmpty { null }).joinToString(" · "))
    } else {
        if (subtitle != null) Text(text = subtitle, maxLines = 1, style = MaterialTheme.typography.bodySmall)
        DetailLine(genreText)
    }
}

@Composable
private fun DetailLine(text: String) {
    if (text.isEmpty()) return
    Text(
        text = text,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
