package eu.kanade.presentation.components.libraryprogress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * One job in the expanded banner: an optional title and bar, its figures as tiles across the whole
 * width, and the entries it works on.
 *
 * @param title shown only when several jobs run, to tell their sections apart.
 * @param fraction share done, or `null` for a job that doesn't report one; drawn only with [title].
 */
@Composable
internal fun JobSection(
    contentColor: Color,
    modifier: Modifier = Modifier,
    title: String? = null,
    fraction: Float? = null,
    tiles: List<StatTile> = emptyList(),
    workingOnLabel: String? = null,
    workingOn: List<String> = emptyList(),
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        title?.let {
            Text(
                text = it,
                color = contentColor,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            JobProgressBar(fraction = fraction, color = contentColor, height = 4.dp)
        }
        StatTileRow(tiles)
        if (workingOn.isNotEmpty()) {
            WorkingOnPanel(label = workingOnLabel, titles = workingOn, contentColor = contentColor)
        }
    }
}

@Composable
private fun WorkingOnPanel(label: String?, titles: List<String>, contentColor: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = contentColor.copy(alpha = 0.1f),
        contentColor = contentColor,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            label?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor.copy(alpha = 0.85f),
                )
            }
            titles.forEach { title ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = contentColor,
                        strokeWidth = 2.dp,
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
