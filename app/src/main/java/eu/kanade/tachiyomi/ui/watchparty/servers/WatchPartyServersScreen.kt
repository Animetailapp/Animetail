package eu.kanade.tachiyomi.ui.watchparty.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.components.AppBar
import eu.kanade.tachiyomi.data.watchparty.connection.ServerChoice
import eu.kanade.tachiyomi.data.watchparty.connection.ServerChoices
import eu.kanade.tachiyomi.ui.watchparty.components.SwitchRow
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Info
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.presentation.core.util.plus

/** Which servers the rooms of this user can go through, and in which order. */
@Composable
fun WatchPartyServersScreen() {
    val navigator = LocalNavigator.current
    val state = rememberServerListState()
    var isAdding by rememberSaveable { mutableStateOf(false) }
    var editedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var isHelpOpen by rememberSaveable { mutableStateOf(false) }
    var isGuideOpen by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = { behavior ->
            AppBar(
                title = stringResource(TLMR.strings.watch_party_servers),
                navigateUp = navigator::pop,
                scrollBehavior = behavior,
            )
        },
    ) { contentPadding ->
        ServerList(
            state = state,
            contentPadding = contentPadding + PaddingValues(MaterialTheme.padding.medium),
            onOpenHelp = { isHelpOpen = true },
            onAdd = { isAdding = true },
            onEdit = { editedKey = it.key },
            onOpenGuide = { isGuideOpen = true },
        )
    }
    val edited = state.choices.find { it.key == editedKey }
    if (isAdding || edited != null) {
        OwnServerSheet(
            edited = edited,
            onSave = { name, address -> state.saveOwn(edited?.server, name, address) },
            onRemove = { edited?.server?.let(state::remove) },
            onDismiss = {
                isAdding = false
                editedKey = null
            },
        )
    }
    if (isHelpOpen) {
        ServerHelpSheet(
            onOpenGuide = {
                isHelpOpen = false
                isGuideOpen = true
            },
            onDismiss = { isHelpOpen = false },
        )
    }
    if (isGuideOpen) {
        ServerGuideSheet(
            onAdd = {
                isGuideOpen = false
                isAdding = true
            },
            onDismiss = { isGuideOpen = false },
        )
    }
}

@Composable
private fun ServerList(
    state: ServerListState,
    contentPadding: PaddingValues,
    onOpenHelp: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (ServerChoice) -> Unit,
    onOpenGuide: () -> Unit,
) {
    val lazyListState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(lazyListState, contentPadding) { from, to ->
        val keys = state.choices.map { it.key }
        state.move(keys.indexOf(from.key), keys.indexOf(to.key))
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = lazyListState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        item(key = "help") {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
                Text(
                    text = stringResource(TLMR.strings.watch_party_servers_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(onClick = onOpenHelp, modifier = Modifier.fillMaxWidth()) {
                    Icon(
                        MaterialSymbols.Rounded.Info,
                        contentDescription = null,
                        Modifier.size(ButtonDefaults.IconSize),
                    )
                    Text(
                        text = stringResource(TLMR.strings.watch_party_help_title),
                        modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
                    )
                }
            }
        }
        items(state.choices, key = { it.key }) { choice ->
            ReorderableItem(reorderableState, choice.key) {
                ServerRow(
                    choice = choice,
                    check = state.checks[choice.server],
                    onEnabledChange = { state.setEnabled(choice.server, it) },
                    onMove = { places -> state.choices.indexOf(choice).let { state.move(it, it + places) } },
                    onEdit = { onEdit(choice) },
                )
            }
        }
        item(key = "open rooms") { OpenRoomsSwitch() }
        item(key = "actions") {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
                Button(
                    onClick = state::checkEnabled,
                    enabled = !state.isChecking && state.choices.any(ServerChoice::isEnabled),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(TLMR.strings.watch_party_server_check)) }
                OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(TLMR.strings.watch_party_server_add))
                }
                TextButton(onClick = onOpenGuide, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(TLMR.strings.watch_party_server_guide))
                }
            }
        }
    }
}

@Composable
private fun OpenRoomsSwitch() {
    val context = LocalContext.current
    val showsOpenRooms = remember { context.appGraph.watchPartyPreferences.showOpenRooms() }
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_show_open_rooms),
        summary = stringResource(TLMR.strings.watch_party_show_open_rooms_summary),
        isChecked = showsOpenRooms.collectAsState().value,
        onChange = showsOpenRooms::set,
    )
}

private val ServerChoice.key: String get() = ServerChoices.idOf(server)
