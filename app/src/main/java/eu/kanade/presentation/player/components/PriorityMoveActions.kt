package eu.kanade.presentation.player.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

private val OuterCorner = 16.dp
private val InnerCorner = 6.dp

/** Current rank on top, then a connected row of first / up / down / last buttons. */
@Composable
internal fun PriorityMoveActions(
    rank: Int,
    count: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveFirst: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onMoveLast: () -> Unit,
    onMoveToPosition: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            RankSummary(rank, count, onMoveToPosition)
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                val buttons = listOf(
                    MoveButton(
                        Icons.Outlined.VerticalAlignTop,
                        AYMR.strings.hoster_priority_move_first,
                        rank > 1,
                        onMoveFirst,
                    ),
                    MoveButton(Icons.Outlined.ArrowUpward, AYMR.strings.hoster_priority_move_up, canMoveUp, onMoveUp),
                    MoveButton(
                        Icons.Outlined.ArrowDownward,
                        AYMR.strings.hoster_priority_move_down,
                        canMoveDown,
                        onMoveDown,
                    ),
                    MoveButton(
                        Icons.Outlined.VerticalAlignBottom,
                        AYMR.strings.hoster_priority_move_last,
                        rank < count,
                        onMoveLast,
                    ),
                )
                buttons.forEachIndexed { index, button ->
                    ConnectedMoveButton(button, connectedShape(index, buttons.size), Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun RankSummary(rank: Int, count: Int, onMoveToPosition: () -> Unit) {
    val description = stringResource(AYMR.strings.hoster_priority_position_of, rank, count)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) { contentDescription = description },
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimatedContent(
                targetState = rank,
                transitionSpec = {
                    val direction = if (targetState < initialState) -1 else 1
                    slideInVertically { it * direction } togetherWith slideOutVertically { -it * direction }
                },
                label = "rank",
            ) { value ->
                Text(
                    text = "#$value",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = stringResource(AYMR.strings.hoster_priority_position_total, count),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        FilledTonalIconButton(onClick = onMoveToPosition) {
            Icon(Icons.Outlined.Edit, contentDescription = stringResource(AYMR.strings.hoster_priority_move_position))
        }
    }
}

private class MoveButton(
    val icon: ImageVector,
    val label: StringResource,
    val enabled: Boolean,
    val onClick: () -> Unit,
)

private fun connectedShape(index: Int, count: Int): RoundedCornerShape {
    val start = if (index == 0) OuterCorner else InnerCorner
    val end = if (index == count - 1) OuterCorner else InnerCorner
    return RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end)
}

@Composable
private fun ConnectedMoveButton(button: MoveButton, shape: RoundedCornerShape, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = button.onClick,
        enabled = button.enabled,
        modifier = modifier.height(64.dp),
        shape = shape,
        color = colors.secondaryContainer.copy(alpha = if (button.enabled) 1f else 0.38f),
        contentColor = colors.onSecondaryContainer.copy(alpha = if (button.enabled) 1f else 0.38f),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(button.icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                text = stringResource(button.label),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp),
            )
        }
    }
}
