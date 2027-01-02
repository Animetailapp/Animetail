package eu.kanade.presentation.player.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.ui.player.loader.VideoOptionPriority
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun PriorityVariantList(order: ServerVariantOrder, onMove: (Int, Int) -> Unit, onReset: () -> Unit) {
    val variants = order.ordered
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SheetSectionTitle(AYMR.strings.hoster_priority_variant_order, Modifier.weight(1f))
            if (order.hasSaved) {
                TextButton(onClick = onReset) {
                    Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(AYMR.strings.hoster_priority_reset_variant_order),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }
        if (order.usingSaved) Hint(AYMR.strings.hoster_priority_saved_variants)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            variants.forEachIndexed { index, variant ->
                VariantRow(
                    label = variantLabel(variant, index, order.usingSaved),
                    index = index,
                    count = variants.size,
                    onMove = onMove.takeIf { order.reorderable },
                )
            }
        }
        if (order.key == null && variants.size > 1) Hint(AYMR.strings.hoster_priority_variant_source)
    }
}

@Composable
private fun VariantRow(label: String, index: Int, count: Int, onMove: ((Int, Int) -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier = Modifier.fillMaxWidth(), shape = rowShape(index, count), color = colors.surfaceContainerHigh) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(26.dp),
                shape = CircleShape,
                color = if (index == 0) colors.primary else colors.surfaceContainerHighest,
                contentColor = if (index == 0) colors.onPrimary else colors.onSurfaceVariant,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text((index + 1).toString(), style = MaterialTheme.typography.labelMedium)
                }
            }
            Text(
                text = label,
                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (onMove != null) {
                IconButton(onClick = { onMove(index, index - 1) }, enabled = index > 0) {
                    Icon(Icons.Outlined.KeyboardArrowUp, stringResource(AYMR.strings.hoster_priority_move_up))
                }
                IconButton(onClick = { onMove(index, index + 1) }, enabled = index < count - 1) {
                    Icon(Icons.Outlined.KeyboardArrowDown, stringResource(AYMR.strings.hoster_priority_move_down))
                }
            }
        }
    }
}

@Composable
internal fun SheetSectionTitle(text: StringResource, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun variantLabel(variant: String, index: Int, usingSaved: Boolean): String {
    if (!usingSaved) return variant
    val tags = listOfNotNull(VideoOptionPriority.audioOf(variant), VideoOptionPriority.qualityOf(variant))
    return tags.joinToString(" · ").ifEmpty { stringResource(AYMR.strings.hoster_priority_saved_variant, index + 1) }
}

@Composable
private fun Hint(text: StringResource) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
