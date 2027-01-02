package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.ui.watchparty.components.CardShape
import eu.kanade.tachiyomi.ui.watchparty.components.SwitchRow
import mihon.app.di.appGraph
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** Whether the host has someone left to open the room to: other networks, or whoever looks for one. */
internal val WatchPartyState.InRoom.canOpenMore: Boolean
    get() = isHost && invitation != null && !room.settings.isLocked && (servers == null || isListed == false)

/** Whether the host is told that not everyone can enter, which can be hidden for a room or for all of them. */
@Composable
internal fun rememberShowsReachNotice(state: WatchPartyState.InRoom): Boolean {
    val preferences = LocalContext.current.appGraph.watchPartyPreferences
    val isOn by remember { preferences.showReachNotice() }.collectAsState()
    val hiddenIn by remember { preferences.reachNoticeHiddenIn() }.collectAsState()
    return isOn && hiddenIn != state.room.id && state.canOpenMore
}

/** Tells the host who can't enter yet. Unfolded, it explains both ways of opening the room and turns them on. */
@Composable
internal fun ReachNotice(state: WatchPartyState.InRoom, manager: WatchPartyManager, modifier: Modifier = Modifier) {
    val preferences = LocalContext.current.appGraph.watchPartyPreferences
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column {
            NoticeHeader(
                isOnline = state.servers != null,
                isExpanded = isExpanded,
                onClick = { isExpanded = !isExpanded },
                onHide = { preferences.reachNoticeHiddenIn().set(state.room.id) },
            )
            AnimatedVisibility(isExpanded) {
                Column(
                    Modifier
                        .padding(horizontal = MaterialTheme.padding.medium)
                        .padding(bottom = MaterialTheme.padding.mediumSmall),
                ) { ReachSwitches(state, manager) }
            }
        }
    }
}

@Composable
private fun NoticeHeader(isOnline: Boolean, isExpanded: Boolean, onClick: () -> Unit, onHide: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val turn by animateFloatAsState(if (isExpanded) 180f else 0f, label = "arrow")
    val expansion = stringResource(
        if (isExpanded) TLMR.strings.watch_party_help_expanded else TLMR.strings.watch_party_help_collapsed,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { stateDescription = expansion }
            .padding(start = MaterialTheme.padding.medium, end = MaterialTheme.padding.extraSmall)
            .padding(vertical = MaterialTheme.padding.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
    ) {
        Icon(
            imageVector = if (isOnline) Icons.Outlined.Link else Icons.Outlined.Wifi,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(20.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(
                    if (isOnline) TLMR.strings.watch_party_notice_unlisted else TLMR.strings.watch_party_notice_network,
                ),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(TLMR.strings.watch_party_notice_open),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        Icon(Icons.Outlined.ExpandMore, contentDescription = null, Modifier.rotate(turn))
        IconButton(onClick = onHide) {
            Icon(Icons.Outlined.Close, stringResource(AYMR.strings.action_hide), Modifier.size(20.dp))
        }
    }
}

@Composable
private fun ReachSwitches(state: WatchPartyState.InRoom, manager: WatchPartyManager) {
    val isOnline = state.servers != null
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_notice_online),
        summary = stringResource(TLMR.strings.watch_party_notice_online_summary),
        isChecked = isOnline,
        // Without a network of its own, nobody could enter.
        isEnabled = !isOnline || state.invitation?.lan != null,
        onChange = { manager.setServers(invitesOnline = it, serverIds = null) },
    )
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_listed),
        summary = stringResource(
            if (isOnline) TLMR.strings.watch_party_listed_summary else TLMR.strings.watch_party_notice_listed_needs,
        ),
        isChecked = state.isListed == true,
        isEnabled = state.isListed != null,
        onChange = manager::setListed,
    )
    StepText(
        stringResource(
            if (state.room.settings.approveJoins) {
                TLMR.strings.watch_party_notice_approval
            } else {
                TLMR.strings.watch_party_notice_settings
            },
        ),
    )
}
