package eu.kanade.tachiyomi.ui.watchparty.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.data.watchparty.connection.PartyServer
import eu.kanade.tachiyomi.data.watchparty.connection.Relay
import eu.kanade.tachiyomi.data.watchparty.connection.ServerChoice
import eu.kanade.tachiyomi.data.watchparty.connection.ServerChoices
import mihon.app.di.appGraph
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.DragHandle
import mihon.icons.materialsymbols.rounded.Edit
import sh.calvin.reorderable.ReorderableCollectionItemScope
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** @param onMove receives how many places, for those who can't drag. */
@Composable
internal fun ReorderableCollectionItemScope.ServerRow(
    choice: ServerChoice,
    check: ServerCheck?,
    onEnabledChange: (Boolean) -> Unit,
    onMove: (Int) -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = choice.displayName()
    val moveUp = stringResource(AYMR.strings.hoster_priority_move_up)
    val moveDown = stringResource(AYMR.strings.hoster_priority_move_down)
    ElevatedCard(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = MaterialTheme.padding.small)
                .padding(end = MaterialTheme.padding.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MaterialSymbols.Rounded.DragHandle,
                contentDescription = name,
                modifier = Modifier
                    .draggableHandle()
                    .semantics {
                        customActions = listOf(
                            CustomAccessibilityAction(moveUp) { true.also { onMove(-1) } },
                            CustomAccessibilityAction(moveDown) { true.also { onMove(1) } },
                        )
                    }
                    .padding(MaterialTheme.padding.medium),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall)) {
                Text(name, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = choice.server.description(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (check != null) CheckText(check)
            }
            if (choice.server is Relay.Own) {
                IconButton(onClick = onEdit) {
                    Icon(MaterialSymbols.Rounded.Edit, stringResource(TLMR.strings.watch_party_server_edit))
                }
            }
            Switch(
                checked = choice.isEnabled,
                onCheckedChange = onEnabledChange,
                modifier = Modifier
                    .padding(start = MaterialTheme.padding.small)
                    .semantics { contentDescription = name },
            )
        }
    }
}

@Composable
private fun CheckText(check: ServerCheck) {
    val (text, color) = when (check) {
        ServerCheck.Checking ->
            TLMR.strings.watch_party_server_checking to MaterialTheme.colorScheme.onSurfaceVariant

        ServerCheck.Works -> TLMR.strings.watch_party_server_works to MaterialTheme.colorScheme.primary

        ServerCheck.Fails -> TLMR.strings.watch_party_server_fails to MaterialTheme.colorScheme.error
    }
    Text(stringResource(text), style = MaterialTheme.typography.bodySmall, color = color)
}

/** The one the user gave it, or what it is. */
@Composable
internal fun ServerChoice.displayName(): String = name.ifBlank { server.displayName() }

@Composable
internal fun PartyServer.nameOfUser(): String {
    val context = LocalContext.current
    val choice = remember(this) {
        ServerChoices.parse(context.appGraph.watchPartyPreferences.servers().get()).find { it.server == this }
    }
    return choice?.displayName() ?: displayName()
}

@Composable
private fun PartyServer.displayName(): String = when (this) {
    is Relay.Animetail -> stringResource(TLMR.strings.watch_party_server_app)
    is PartyServer.Public -> stringResource(TLMR.strings.watch_party_server_public)
    is PartyServer.Syncplay -> stringResource(TLMR.strings.watch_party_server_syncplay)
    is Relay.Own -> stringResource(TLMR.strings.watch_party_server_own)
}

@Composable
private fun PartyServer.description(): String = stringResource(
    when (this) {
        is Relay.Animetail -> TLMR.strings.watch_party_server_app_summary
        is PartyServer.Public -> TLMR.strings.watch_party_server_public_summary
        is PartyServer.Syncplay -> TLMR.strings.watch_party_server_syncplay_summary
        is Relay.Own -> TLMR.strings.watch_party_server_own_summary
    },
)
