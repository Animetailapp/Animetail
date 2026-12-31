package eu.kanade.tachiyomi.ui.watchparty.servers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import mihon.icons.materialsymbols.MaterialSymbols
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** What someone may want, each with the server for it. */
@Composable
internal fun ServerNeeds(selected: ServerHelp, onSelect: (ServerHelp) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        // Large text needs the whole width, or its words would be split.
        val perRow = if (maxWidth / LocalDensity.current.fontScale >= TWO_COLUMNS) 2 else 1
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            ServerHelp.entries.chunked(perRow).forEach { servers ->
                Row(
                    modifier = Modifier.height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                ) {
                    servers.forEach { server ->
                        NeedTile(server, server == selected, { onSelect(server) }, Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun NeedTile(server: ServerHelp, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = if (isSelected) colors.primaryContainer else colors.surfaceContainer,
        contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
        border = if (isSelected) BorderStroke(2.dp, colors.primary) else null,
    ) {
        Column(
            modifier = Modifier
                .selectable(isSelected, role = Role.RadioButton, onClick = onClick)
                .padding(MaterialTheme.padding.medium),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                Icon(server.icon, contentDescription = null, Modifier.size(20.dp), tint = colors.primary)
                Text(stringResource(server.shortTitle), style = MaterialTheme.typography.labelLarge)
            }
            Text(stringResource(server.need), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private val TWO_COLUMNS = 270.dp
