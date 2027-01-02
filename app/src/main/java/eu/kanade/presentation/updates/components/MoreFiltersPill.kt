package eu.kanade.presentation.updates.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Pill that opens the extra filters. It is never "selected" like the quick filters; it only turns
 * highlighted, with the number of active filters, when some of them are on.
 *
 * @param iconOnly shows only the icon, plus the count when filters are on, to fit next to the quick filters.
 */
@Composable
fun MoreFiltersPill(
    activeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconOnly: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val active = activeCount > 0
    val label = stringResource(TLMR.strings.updates_more_filters)

    Row(
        modifier = modifier
            .height(32.dp)
            .clip(CircleShape)
            .background(if (active) colors.secondaryContainer else colors.surfaceContainerHigh)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(horizontal = if (iconOnly && !active) 8.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Tune,
            contentDescription = null,
            modifier = Modifier.size(if (iconOnly) 18.dp else 16.dp),
            tint = if (active) colors.onSecondaryContainer else colors.onSurfaceVariant,
        )
        if (!iconOnly || active) {
            Text(
                text = when {
                    iconOnly -> activeCount.toString()
                    active -> "$label · $activeCount"
                    else -> label
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (active) colors.onSecondaryContainer else colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
