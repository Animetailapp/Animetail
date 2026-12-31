package eu.kanade.tachiyomi.ui.watchparty.servers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.ui.watchparty.components.CardShape
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.Close
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/**
 * What sets the servers apart, with one of them lit up. What all of them have is said once.
 *
 * That one is only of the table: changing what is over it would move it away from the finger.
 */
@Composable
internal fun ServerComparison(modifier: Modifier = Modifier) {
    var selected by rememberSaveable { mutableStateOf(ServerHelp.App) }
    val (shared, different) = ServerFeature.entries.partition { it.servers.size == ServerHelp.entries.size }
    val names = shared.map { stringResource(it.title) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        BoxWithConstraints {
            val isWide = maxWidth >= WIDE_TABLE
            Column {
                TableRow(title = "", isWide) { server, cell ->
                    ServerHeader(server, server == selected, { selected = it }, cell)
                }
                different.forEach { feature ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TableRow(stringResource(feature.title), isWide) { server, cell ->
                        Availability(server in feature.servers, server, server == selected, cell)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = stringResource(TLMR.strings.watch_party_help_shared, names.joinToString { it.lowercase() }),
                    modifier = Modifier.padding(MaterialTheme.padding.medium),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/** The name goes over its marks where there is no room next to them. */
@Composable
private fun TableRow(title: String, isWide: Boolean, cell: @Composable (ServerHelp, Modifier) -> Unit) {
    val cells = @Composable { modifier: Modifier ->
        Row(
            modifier.padding(horizontal = MaterialTheme.padding.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ServerHelp.entries.forEach { cell(it, Modifier.weight(1f)) }
        }
    }
    if (isWide) {
        Row(Modifier.padding(vertical = MaterialTheme.padding.medium), verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                Modifier.weight(1f).padding(start = MaterialTheme.padding.medium),
                style = MaterialTheme.typography.bodyMedium,
            )
            cells(Modifier.weight(2f))
        }
    } else {
        Column(
            modifier = Modifier.padding(vertical = MaterialTheme.padding.medium),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
        ) {
            if (title.isNotEmpty()) {
                Text(
                    text = title,
                    modifier = Modifier.padding(horizontal = MaterialTheme.padding.medium),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            cells(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ServerHeader(server: ServerHelp, isSelected: Boolean, onSelect: (ServerHelp) -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .padding(horizontal = MaterialTheme.padding.extraSmall)
            .clip(MaterialTheme.shapes.large)
            .background(if (isSelected) colors.primaryContainer else Color.Transparent)
            .selectable(isSelected, role = Role.Tab) { onSelect(server) }
            .padding(vertical = MaterialTheme.padding.mediumSmall, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        val content = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant
        Icon(server.icon, contentDescription = null, Modifier.size(22.dp), tint = content)
        Text(
            text = stringResource(server.shortTitle),
            style = MaterialTheme.typography.labelMedium,
            color = content,
            textAlign = TextAlign.Center,
            maxLines = 1,
            // The columns are narrow with large text, and a cut name can't be told apart.
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 12.sp),
        )
    }
}

@Composable
private fun Availability(isAvailable: Boolean, server: ServerHelp, isSelected: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val answer = if (isAvailable) TLMR.strings.watch_party_help_yes else TLMR.strings.watch_party_help_no
    val (container, content) = when {
        !isAvailable -> Color.Transparent to colors.outline
        isSelected -> colors.primary to colors.onPrimary
        else -> colors.secondaryContainer to colors.onSecondaryContainer
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        Icon(
            imageVector = with(MaterialSymbols.Rounded) { if (isAvailable) Check else Close },
            contentDescription = stringResource(answer, stringResource(server.title)),
            modifier = Modifier.background(container, CircleShape).padding(6.dp).size(20.dp),
            tint = content,
        )
    }
}

private val WIDE_TABLE = 440.dp
