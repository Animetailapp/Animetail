package eu.kanade.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.components.material.TabText
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Pill-shaped tab switcher: the selected tab fills with the primary colour.
 *
 * @param tabs the tabs to show, each with an optional icon.
 * @param selectedIndex index of the selected tab.
 * @param onSelect called with the index of the tapped tab.
 */
@Composable
fun SegmentedTabRow(
    tabs: List<TabContent>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = MaterialTheme.padding.medium,
                top = MaterialTheme.padding.small,
                end = MaterialTheme.padding.medium,
                bottom = MaterialTheme.padding.extraSmall,
            )
            .height(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tabs.forEachIndexed { index, tab ->
            SegmentedTab(
                tab = tab,
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SegmentedTab(
    tab: TabContent,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(if (selected) colors.primary else colors.surfaceContainerHigh)
    val content by animateColorAsState(if (selected) colors.onPrimary else colors.onSurfaceVariant)

    CompositionLocalProvider(LocalContentColor provides content) {
        Row(
            modifier = modifier
                .height(36.dp)
                .clip(CircleShape)
                .background(background)
                .selectable(selected = selected, role = Role.Tab, onClick = onClick),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tab.icon?.let { Icon(imageVector = it, contentDescription = null) }
            TabText(text = stringResource(tab.titleRes), badgeCount = tab.badgeNumber)
        }
    }
}
