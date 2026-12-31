package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.connection.syncplay.SyncplayPlace
import eu.kanade.tachiyomi.data.watchparty.sharing.onlineLink
import eu.kanade.tachiyomi.util.system.copyToClipboard
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** What to write in the app of Syncplay for computers. */
@Composable
internal fun SyncplayHelp(place: SyncplayPlace) {
    val context = LocalContext.current
    val help = stringResource(TLMR.strings.watch_party_syncplay_computer_help)
    val server = stringResource(TLMR.strings.watch_party_syncplay_server)
    val room = stringResource(TLMR.strings.watch_party_syncplay_room)
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall)) {
        Text(
            stringResource(TLMR.strings.watch_party_syncplay_computer),
            style = MaterialTheme.typography.titleSmall,
        )
        StepText(help)
        CopyRow(server, place.address.toString())
        CopyRow(room, place.roomName)
        VideoLinks()
        OutlinedButton(
            onClick = { context.shareInvitation("$help\n\n$server: ${place.address}\n$room: ${place.roomName}") },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Outlined.Share, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
            Text(
                stringResource(TLMR.strings.watch_party_syncplay_share),
                Modifier.padding(start = ButtonDefaults.IconSpacing),
            )
        }
    }
}

/** Syncplay doesn't bring the video, so the computer gets it from this device or from its source. */
@Composable
private fun VideoLinks() {
    val context = LocalContext.current
    val manager = remember { context.appGraph.watchPartyManager }
    val scope = rememberCoroutineScope()
    val state by manager.state.collectAsState()
    val video = (state as? WatchPartyState.InRoom)?.ownVideo
    if (video == null) {
        StepText(stringResource(TLMR.strings.watch_party_video_link_none))
        return
    }
    val networkLabel = stringResource(TLMR.strings.watch_party_video_link_network)
    val unavailable = stringResource(TLMR.strings.watch_party_video_link_unavailable)
    CopyRow(networkLabel, stringResource(TLMR.strings.watch_party_video_link_network_summary)) {
        scope.launch {
            manager.linkForComputer()?.let { context.copyToClipboard(networkLabel, it) } ?: context.toast(unavailable)
        }
    }
    val onlineLink = video.onlineLink ?: return
    val onlineLabel = stringResource(TLMR.strings.watch_party_video_link_online)
    CopyRow(onlineLabel, stringResource(TLMR.strings.watch_party_video_link_online_summary)) {
        context.copyToClipboard(onlineLabel, onlineLink)
    }
}

@Composable
private fun CopyRow(label: String, value: String) {
    val context = LocalContext.current
    CopyRow(label, value) { context.copyToClipboard(label, value) }
}

@Composable
private fun CopyRow(label: String, text: String, onCopy: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClickLabel = stringResource(MR.strings.action_copy_to_clipboard), onClick = onCopy)
            .padding(vertical = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
        Icon(
            Icons.Outlined.ContentCopy,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
