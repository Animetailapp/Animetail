package eu.kanade.presentation.player.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

private val DownloadSuffix = Regex("""\s+(Download|Descarga)$""", RegexOption.IGNORE_CASE)

private val BlockCorner = 20.dp
private val JoinCorner = 4.dp

/** Corners of a row inside a block of connected rows: rounded only at the outer ends. */
internal fun rowShape(index: Int, count: Int): RoundedCornerShape {
    val top = if (index == 0) BlockCorner else JoinCorner
    val bottom = if (index == count - 1) BlockCorner else JoinCorner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
internal fun PriorityRow(
    name: String,
    rank: Int,
    automatic: Boolean,
    sources: List<String>,
    variantCount: Int,
    category: HosterCategory?,
    positionInBlock: Int,
    blockSize: Int,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    dragging: Boolean = false,
    dragHandle: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val title = remember(name, category) {
        if (category == HosterCategory.Download) name.replace(DownloadSuffix, "") else name
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (positionInBlock == 0) 0.dp else 2.dp),
        shape = rowShape(positionInBlock, blockSize),
        color = if (dragging) colors.surfaceContainerHighest else colors.surfaceContainerHigh,
        shadowElevation = if (dragging) 8.dp else 0.dp,
        tonalElevation = if (dragging) 4.dp else 0.dp,
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .defaultMinSize(minHeight = 64.dp)
                .padding(start = if (dragHandle == null) 16.dp else 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            dragHandle?.invoke()
            RankBadge(rank, automatic)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (automatic) colors.onSurface else colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                SupportingLine(category, sources, variantCount)
            }
            Switch(checked = automatic, onCheckedChange = { onToggle() })
        }
    }
}

@Composable
private fun RankBadge(rank: Int, automatic: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.size(28.dp),
        shape = CircleShape,
        color = if (automatic) colors.primaryContainer else colors.surfaceContainerHighest,
        contentColor = if (automatic) colors.onPrimaryContainer else colors.onSurfaceVariant,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = rank.toString(), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SupportingLine(category: HosterCategory?, sources: List<String>, variantCount: Int) {
    val colors = MaterialTheme.colorScheme
    val details = buildList {
        if (sources.isNotEmpty()) add(sources.joinToString(" · "))
        if (variantCount > 0) add(stringResource(AYMR.strings.hoster_priority_variant_count, variantCount))
    }.joinToString(" · ")
    if (category == null && details.isEmpty()) return
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (category != null) CategoryTag(category)
        if (details.isNotEmpty()) {
            Text(
                text = details,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
