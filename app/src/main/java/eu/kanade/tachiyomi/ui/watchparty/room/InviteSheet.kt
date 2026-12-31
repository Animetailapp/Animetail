package eu.kanade.tachiyomi.ui.watchparty.room

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.connection.InvitationLink
import eu.kanade.tachiyomi.data.watchparty.connection.RoomInvitation
import eu.kanade.tachiyomi.ui.watchparty.components.IconBadge
import eu.kanade.tachiyomi.ui.watchparty.components.PartyCard
import eu.kanade.tachiyomi.ui.watchparty.components.QrCode
import eu.kanade.tachiyomi.ui.watchparty.components.TwoPartSheet
import eu.kanade.tachiyomi.util.system.copyToClipboard
import eu.kanade.tachiyomi.util.system.toast
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** Each way of inviting in a card of its own, with the friends first as they only need a tap. */
@Composable
internal fun InviteSheet(state: WatchPartyState.InRoom, manager: WatchPartyManager, onDismiss: () -> Unit) {
    val invitation = state.invitation ?: return
    TwoPartSheet(
        onDismissRequest = onDismiss,
        title = stringResource(TLMR.strings.watch_party_invite_title),
        firstShare = .55f,
        first = {
            InviteFriends(state, manager)
            LinkCard(invitation)
        },
        second = {
            QrCard(invitation)
            invitation.online?.syncplay?.let { InviteWay { SyncplayHelp(it) } }
            if (state.isHost) {
                RenewInvitation(onRenew = { manager.asHost { renewInvitation() } })
            } else {
                StepText(stringResource(TLMR.strings.watch_party_guest_invites))
            }
        },
    )
}

@Composable
internal fun InviteWay(content: @Composable () -> Unit) =
    PartyCard(color = MaterialTheme.colorScheme.surface) { content() }

@Composable
internal fun InviteHeading(icon: ImageVector, title: StringResource, summary: StringResource) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
    ) {
        IconBadge(icon)
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            StepText(stringResource(summary))
        }
    }
}

@Composable
private fun LinkCard(invitation: RoomInvitation) {
    val context = LocalContext.current
    InviteWay {
        InviteHeading(
            icon = Icons.Outlined.Link,
            title = TLMR.strings.watch_party_invite_link,
            summary = TLMR.strings.watch_party_invite_link_summary,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
            FilledTonalButton(
                onClick = { context.copyToClipboard(invitation.name, InvitationLink.of(invitation)) },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                Text(
                    text = stringResource(MR.strings.copy),
                    modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
                    maxLines = 1,
                )
            }
            Button(onClick = { context.share(invitation) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.Share, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                Text(
                    text = stringResource(MR.strings.action_share),
                    modifier = Modifier.padding(start = ButtonDefaults.IconSpacing),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun QrCard(invitation: RoomInvitation) {
    InviteWay {
        InviteHeading(
            icon = Icons.Outlined.QrCode2,
            title = TLMR.strings.watch_party_invite_qr,
            summary = if (invitation.online == null) {
                TLMR.strings.watch_party_invite_help
            } else {
                TLMR.strings.watch_party_invite_short_help
            },
        )
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            QrCode(
                text = InvitationLink.of(invitation),
                contentDescription = stringResource(TLMR.strings.watch_party_qr),
                modifier = Modifier.widthIn(max = 240.dp),
            )
        }
    }
}

/** For when the last one reached someone it shouldn't. */
@Composable
private fun RenewInvitation(onRenew: () -> Unit) {
    val context = LocalContext.current
    val renewed = stringResource(TLMR.strings.watch_party_invitation_renewed)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        TextButton(
            onClick = {
                onRenew()
                context.toast(renewed)
            },
        ) { Text(stringResource(TLMR.strings.watch_party_renew_invitation)) }
        StepText(stringResource(TLMR.strings.watch_party_renew_invitation_summary))
    }
}

private fun Context.share(invitation: RoomInvitation) =
    shareInvitation(
        stringResource(TLMR.strings.watch_party_share_text, invitation.name) + "\n\n" + InvitationLink.of(invitation),
    )

internal fun Context.shareInvitation(text: String) {
    val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(intent, stringResource(TLMR.strings.watch_party_invite)))
}
