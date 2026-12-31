package eu.kanade.tachiyomi.ui.watchparty.servers

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.watchparty.components.CardShape
import eu.kanade.tachiyomi.ui.watchparty.components.CollapsibleSection
import eu.kanade.tachiyomi.ui.watchparty.components.IconBadge
import eu.kanade.tachiyomi.ui.watchparty.components.PartyCard
import eu.kanade.tachiyomi.ui.watchparty.components.PartySheet
import eu.kanade.tachiyomi.ui.watchparty.components.SectionTitle
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.Info
import mihon.icons.materialsymbols.rounded.VerifiedUser
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** Helps to choose between the servers: from what the user needs to how they differ. */
@Composable
internal fun ServerHelpSheet(onOpenGuide: () -> Unit, onDismiss: () -> Unit) {
    var server by rememberSaveable { mutableStateOf(ServerHelp.App) }
    PartySheet(
        title = stringResource(TLMR.strings.watch_party_help_title),
        subtitle = stringResource(TLMR.strings.watch_party_help_subtitle),
        onDismissRequest = onDismiss,
    ) {
        Recommendation()
        SectionTitle(stringResource(TLMR.strings.watch_party_help_need))
        ServerNeeds(selected = server, onSelect = { server = it })
        AnimatedContent(server, label = "server") { shown ->
            ServerDetails(shown, onOpenGuide = onOpenGuide.takeIf { shown == ServerHelp.Own })
        }
        SectionTitle(stringResource(TLMR.strings.watch_party_help_compare))
        ServerComparison()
        CollapsibleSection(
            title = stringResource(TLMR.strings.watch_party_help_all),
            icon = MaterialSymbols.Rounded.Info,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium)) {
                Point(MaterialSymbols.Rounded.Check, stringResource(TLMR.strings.watch_party_help_all_direct))
                Point(MaterialSymbols.Rounded.Check, stringResource(TLMR.strings.watch_party_help_all_video))
            }
        }
    }
}

@Composable
private fun Recommendation() {
    Surface(shape = CardShape, color = MaterialTheme.colorScheme.primaryContainer) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(MaterialTheme.padding.medium),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
        ) {
            Icon(MaterialSymbols.Rounded.VerifiedUser, contentDescription = null)
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall)) {
                Text(
                    text = stringResource(TLMR.strings.watch_party_help_recommended),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(TLMR.strings.watch_party_help_recommended_text),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/** @param onOpenGuide how to set it up, null when it needs nothing. */
@Composable
private fun ServerDetails(server: ServerHelp, onOpenGuide: (() -> Unit)?) {
    PartyCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
        ) {
            IconBadge(server.icon)
            Column(Modifier.weight(1f)) {
                Text(stringResource(server.title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(server.bestFor),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        server.advantages.forEach {
            Point(MaterialSymbols.Rounded.Check, stringResource(it), MaterialTheme.colorScheme.primary)
        }
        Text(
            text = stringResource(TLMR.strings.watch_party_help_considerations),
            style = MaterialTheme.typography.labelLarge,
        )
        server.considerations.forEach { Point(MaterialSymbols.Rounded.Info, stringResource(it)) }
        if (onOpenGuide != null) {
            Button(onClick = onOpenGuide, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(TLMR.strings.watch_party_server_guide))
            }
        }
    }
}

@Composable
private fun Point(icon: ImageVector, text: String, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall)) {
        Icon(icon, contentDescription = null, Modifier.size(20.dp), tint)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
