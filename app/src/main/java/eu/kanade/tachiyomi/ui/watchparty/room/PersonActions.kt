package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.connection.syncplay.SyncplayRoom
import eu.kanade.tachiyomi.data.watchparty.room.Participant
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** What this user can do with [participant], side by side. Nothing when there isn't anything. */
@Composable
internal fun PersonActions(
    participant: Participant,
    state: WatchPartyState.InRoom,
    onRename: () -> Unit,
    onAskFriend: () -> Unit,
    onRemoveFriend: () -> Unit,
    onMute: () -> Unit,
    onExpel: () -> Unit,
) {
    val isSelf = participant.id == state.selfId
    val canAskFriend = state.canAskFriend(participant)
    val isManaged = state.isHost && !isSelf
    val isFriend = !isSelf && state.isFriend(participant)
    if (!isSelf && !canAskFriend && !isFriend && !isManaged) {
        if (state.isTooFarToAsk(participant)) StepText(stringResource(TLMR.strings.watch_party_friend_only_host))
        return
    }
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        if (isSelf) {
            PersonAction(Icons.Outlined.Edit, stringResource(TLMR.strings.watch_party_change_name), onRename)
        }
        if (canAskFriend) {
            PersonAction(
                icon = Icons.Outlined.PersonAdd,
                text = stringResource(TLMR.strings.watch_party_add_friend),
                onClick = onAskFriend,
                color = colors.primary,
                contentColor = colors.onPrimary,
            )
        }
        if (isFriend) {
            PersonAction(
                icon = Icons.Outlined.PersonRemove,
                text = stringResource(TLMR.strings.watch_party_remove_friend),
                onClick = onRemoveFriend,
            )
        }
        if (isManaged) {
            val icons = Icons.AutoMirrored.Outlined
            PersonAction(
                icon = if (participant.isMuted) icons.VolumeUp else icons.VolumeOff,
                text = stringResource(
                    if (participant.isMuted) TLMR.strings.watch_party_unmute else TLMR.strings.watch_party_mute,
                ),
                onClick = onMute,
            )
            // Syncplay has no way to take anyone out.
            if (!SyncplayRoom.isFromSyncplay(participant.id)) {
                PersonAction(
                    icon = Icons.Outlined.Block,
                    text = stringResource(TLMR.strings.watch_party_expel),
                    onClick = onExpel,
                    color = colors.error,
                    contentColor = colors.onError,
                )
            }
        }
    }
}

@Composable
private fun RowScope.PersonAction(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.weight(1f).fillMaxHeight(),
        shape = MaterialTheme.shapes.large,
        color = color,
        contentColor = contentColor,
    ) {
        Column(
            modifier = Modifier.padding(MaterialTheme.padding.mediumSmall),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(
                MaterialTheme.padding.extraSmall,
                Alignment.CenterVertically,
            ),
        ) {
            Icon(icon, contentDescription = null)
            Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
}
