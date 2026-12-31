package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.connection.InvitationLink
import eu.kanade.tachiyomi.data.watchparty.connection.RoomInvitation
import eu.kanade.tachiyomi.ui.watchparty.components.QrCode
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** In the room while its host is alone, as inviting is the first thing to do. */
@Composable
internal fun InviteCard(
    state: WatchPartyState.InRoom,
    invitation: RoomInvitation,
    manager: WatchPartyManager,
    modifier: Modifier = Modifier,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(MaterialTheme.padding.medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
        ) {
            QrCode(
                text = InvitationLink.of(invitation),
                contentDescription = stringResource(TLMR.strings.watch_party_qr),
                modifier = Modifier.width(132.dp).clickable { isExpanded = true },
            )
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
                Text(
                    text = stringResource(TLMR.strings.watch_party_invite_title),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(TLMR.strings.watch_party_invite_short_help),
                    style = MaterialTheme.typography.bodySmall,
                )
                state.isReachableOnline?.let {
                    val text = if (it) {
                        TLMR.strings.watch_party_online_ready
                    } else {
                        TLMR.strings.watch_party_online_connecting
                    }
                    StepText(stringResource(text))
                }
                OutlinedButton(onClick = {
                    isExpanded = true
                }) { Text(stringResource(TLMR.strings.watch_party_invite)) }
            }
        }
    }
    if (isExpanded) InviteSheet(state, manager, onDismiss = { isExpanded = false })
}
