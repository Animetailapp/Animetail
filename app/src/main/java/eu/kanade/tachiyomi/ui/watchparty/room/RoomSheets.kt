package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.ui.watchparty.components.CollapsibleSection
import eu.kanade.tachiyomi.ui.watchparty.components.PartySheet
import eu.kanade.tachiyomi.ui.watchparty.components.SwitchRow
import eu.kanade.tachiyomi.ui.watchparty.components.UserName
import eu.kanade.tachiyomi.ui.watchparty.settings.ChatSettings
import eu.kanade.tachiyomi.ui.watchparty.settings.EntryRules
import eu.kanade.tachiyomi.ui.watchparty.settings.GuestRules
import eu.kanade.tachiyomi.ui.watchparty.settings.OverVideoSettings
import eu.kanade.tachiyomi.ui.watchparty.settings.PlaybackSettings
import eu.kanade.tachiyomi.ui.watchparty.settings.RoomServers
import eu.kanade.tachiyomi.ui.watchparty.settings.rememberServerChoices
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/** Those who aren't the host only see what is of their own device. */
@Composable
internal fun RoomSettingsSheet(state: WatchPartyState.InRoom, manager: WatchPartyManager, onDismiss: () -> Unit) {
    val color = MaterialTheme.colorScheme.surface
    PartySheet(stringResource(TLMR.strings.watch_party_settings), onDismiss) {
        UserName(state.selfName, manager::changeUserName)
        if (state.isHost) {
            CollapsibleSection(
                title = stringResource(TLMR.strings.watch_party_section_entry),
                summary = stringResource(TLMR.strings.watch_party_section_entry_summary),
                icon = Icons.Outlined.MeetingRoom,
                color = color,
                startsExpanded = true,
            ) { EntrySettings(state, manager) }
            CollapsibleSection(
                title = stringResource(TLMR.strings.watch_party_section_reach),
                summary = stringResource(TLMR.strings.watch_party_section_reach_summary),
                icon = Icons.Outlined.Public,
                color = color,
            ) { ReachSettings(state, manager) }
            CollapsibleSection(
                title = stringResource(TLMR.strings.watch_party_section_guests),
                summary = stringResource(TLMR.strings.watch_party_section_guests_summary),
                icon = Icons.Outlined.Group,
                color = color,
            ) { GuestRules(state.room.settings, manager::changeRoomSettings) }
        }
        CollapsibleSection(
            title = stringResource(TLMR.strings.watch_party_section_playback),
            summary = stringResource(TLMR.strings.watch_party_section_playback_summary),
            icon = Icons.Outlined.Sync,
            color = color,
            startsExpanded = !state.isHost,
        ) { PlaybackSettings(state.isHost) }
        CollapsibleSection(
            title = stringResource(TLMR.strings.watch_party_section_chat),
            summary = stringResource(TLMR.strings.watch_party_section_chat_summary),
            icon = Icons.AutoMirrored.Outlined.Chat,
            color = color,
        ) { ChatSettings() }
        CollapsibleSection(
            title = stringResource(TLMR.strings.watch_party_section_video),
            summary = stringResource(TLMR.strings.watch_party_section_video_summary),
            icon = Icons.Outlined.Subtitles,
            color = color,
        ) { OverVideoSettings() }
    }
}

@Composable
private fun EntrySettings(state: WatchPartyState.InRoom, manager: WatchPartyManager) {
    val settings = state.room.settings
    EntryRules(settings, manager::changeRoomSettings)
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_locked),
        summary = stringResource(
            if (state.invitation?.online?.syncplay != null) {
                TLMR.strings.watch_party_locked_syncplay
            } else {
                TLMR.strings.watch_party_locked_summary
            },
        ),
        isChecked = settings.isLocked,
        onChange = { manager.changeRoomSettings(settings.copy(isLocked = it)) },
    )
}

/** From where people come in, which can change while the room is open. */
@Composable
private fun ReachSettings(state: WatchPartyState.InRoom, manager: WatchPartyManager) {
    val invitation = state.invitation ?: return
    val servers = state.servers
    state.isDiscoverable?.let { isDiscoverable ->
        SwitchRow(
            title = stringResource(TLMR.strings.watch_party_discoverable),
            summary = stringResource(TLMR.strings.watch_party_discoverable_summary),
            isChecked = isDiscoverable,
            onChange = manager::setDiscoverable,
        )
    }
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_online),
        summary = stringResource(TLMR.strings.watch_party_online_summary),
        isChecked = servers != null,
        // Without a network of its own, nobody could enter.
        isEnabled = servers == null || invitation.lan != null,
        onChange = { manager.setServers(invitesOnline = it, serverIds = null) },
    )
    state.isListed?.let { isListed ->
        SwitchRow(
            title = stringResource(TLMR.strings.watch_party_listed),
            summary = stringResource(TLMR.strings.watch_party_listed_summary),
            isChecked = isListed,
            onChange = manager::setListed,
        )
    }
    if (servers != null) {
        RoomServers(
            choices = rememberServerChoices(),
            used = servers,
            hasPassword = invitation.needsPassword,
            onChange = { manager.setServers(invitesOnline = true, serverIds = it) },
        )
        StepText(stringResource(TLMR.strings.watch_party_room_servers_change))
    }
}

/** Closing a room ends it for everyone, so the host is asked first. */
@Composable
internal fun CloseRoomDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(TLMR.strings.watch_party_close_room)) },
        text = { Text(stringResource(TLMR.strings.watch_party_close_room_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(TLMR.strings.watch_party_close_room)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(MR.strings.action_cancel)) } },
    )
}
