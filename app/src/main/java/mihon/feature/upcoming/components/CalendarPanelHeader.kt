package mihon.feature.upcoming.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.KeyboardArrowLeft
import mihon.icons.materialsymbols.rounded.KeyboardArrowRight

/**
 * Title of the visible period with the previous, next and week/month buttons on its right.
 *
 * @param toggleIcon icon of the button that switches between the week and the month view.
 */
@Composable
fun CalendarPanelHeader(
    title: String,
    previousDescription: String,
    nextDescription: String,
    toggleIcon: ImageVector,
    toggleDescription: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            HeaderButton(MaterialSymbols.Rounded.KeyboardArrowLeft, previousDescription, onPrevious)
            HeaderButton(MaterialSymbols.Rounded.KeyboardArrowRight, nextDescription, onNext)
            HeaderButton(toggleIcon, toggleDescription, onToggle)
        }
    }
}

@Composable
private fun HeaderButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
        Icon(imageVector = icon, contentDescription = description)
    }
}

/** The weekday initials above the day cells, one centered per column. */
@Composable
fun WeekdayInitials(initials: List<String>, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CellGap),
    ) {
        initials.forEach { initial ->
            Text(
                text = initial,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

internal val CellGap = 6.dp
