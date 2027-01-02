package eu.kanade.tachiyomi.ui.watchparty.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.data.watchparty.room.RoomOptions
import eu.kanade.tachiyomi.data.watchparty.room.RoomSettings
import eu.kanade.tachiyomi.ui.watchparty.components.ChoiceRow
import eu.kanade.tachiyomi.ui.watchparty.components.SwitchRow
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Who can find the room and through where.
 *
 * @param servers which ones it uses, shown once people of other networks can enter.
 */
@Composable
internal fun RoomReach(
    options: RoomOptions,
    onChange: (RoomOptions) -> Unit,
    servers: (@Composable () -> Unit)? = null,
) {
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_discoverable),
        summary = stringResource(TLMR.strings.watch_party_discoverable_summary),
        isChecked = options.isDiscoverable,
        onChange = { onChange(options.copy(isDiscoverable = it)) },
    )
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_online),
        summary = stringResource(TLMR.strings.watch_party_online_summary),
        isChecked = options.invitesOnline,
        onChange = { onChange(options.copy(invitesOnline = it)) },
    )
    AnimatedVisibility(options.invitesOnline) {
        Column {
            SwitchRow(
                title = stringResource(TLMR.strings.watch_party_listed),
                summary = stringResource(TLMR.strings.watch_party_listed_summary),
                isChecked = options.isListed,
                onChange = { onChange(options.copy(isListed = it)) },
            )
            servers?.invoke()
        }
    }
}

/** Who can enter a room opened this way. */
internal val RoomOptions.reach: StringResource
    get() = when {
        invitesOnline && isListed -> TLMR.strings.watch_party_reach_everyone
        invitesOnline -> TLMR.strings.watch_party_reach_online
        else -> TLMR.strings.watch_party_reach_network
    }

/** Who has to wait for the host to let them in. */
@Composable
internal fun EntryRules(settings: RoomSettings, onChange: (RoomSettings) -> Unit) {
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_approve_joins),
        summary = stringResource(TLMR.strings.watch_party_approve_joins_summary),
        isChecked = settings.approveJoins,
        onChange = { onChange(settings.copy(approveJoins = it)) },
    )
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_let_friends_in),
        summary = stringResource(TLMR.strings.watch_party_let_friends_in_summary),
        // Without asking, everyone enters right away.
        isChecked = settings.letFriendsIn || !settings.approveJoins,
        isEnabled = settings.approveJoins,
        onChange = { onChange(settings.copy(letFriendsIn = it)) },
    )
    ChoiceRow(
        title = stringResource(TLMR.strings.watch_party_invitation_life),
        summary = stringResource(TLMR.strings.watch_party_invitation_life_summary),
        options = INVITATION_MINUTES,
        selected = settings.invitationMinutes,
        label = { invitationLife(it) },
        onSelect = { onChange(settings.copy(invitationMinutes = it)) },
    )
}

private val INVITATION_MINUTES = listOf(null, 15, 60, 24 * 60)

@Composable
private fun invitationLife(minutes: Int?) = when {
    minutes == null -> stringResource(TLMR.strings.watch_party_invitation_life_room)
    minutes < 60 -> stringResource(TLMR.strings.watch_party_minutes, minutes)
    else -> stringResource(TLMR.strings.watch_party_hours, minutes / 60)
}

/** What the others can do in the room. */
@Composable
internal fun GuestRules(settings: RoomSettings, onChange: (RoomSettings) -> Unit) {
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_allow_chat),
        summary = stringResource(TLMR.strings.watch_party_allow_chat_summary),
        isChecked = settings.participantsCanChat,
        onChange = { onChange(settings.copy(participantsCanChat = it)) },
    )
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_allow_votes),
        summary = stringResource(TLMR.strings.watch_party_allow_votes_summary),
        isChecked = settings.participantsCanVote,
        onChange = { onChange(settings.copy(participantsCanVote = it)) },
    )
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_allow_polls),
        summary = stringResource(TLMR.strings.watch_party_allow_polls_summary),
        isChecked = settings.participantsCanStartPolls,
        onChange = { onChange(settings.copy(participantsCanStartPolls = it)) },
    )
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_allow_invites),
        summary = stringResource(TLMR.strings.watch_party_allow_invites_summary),
        isChecked = settings.participantsCanInvite,
        onChange = { onChange(settings.copy(participantsCanInvite = it)) },
    )
    SwitchRow(
        title = stringResource(TLMR.strings.watch_party_allow_other),
        summary = stringResource(TLMR.strings.watch_party_allow_other_summary),
        isChecked = settings.participantsCanWatchOther,
        onChange = { onChange(settings.copy(participantsCanWatchOther = it)) },
    )
}
