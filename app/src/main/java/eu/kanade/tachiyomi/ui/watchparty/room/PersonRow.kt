package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.ui.watchparty.components.PartyTag
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Who they are and how they go. The rest of what is known is in [PersonSheet].
 *
 * @param position where they are in the video, null when it isn't known.
 * @param surface the color it's on.
 */
@Composable
internal fun PersonRow(
    person: Person,
    room: WatchPartyState.InRoom,
    position: String?,
    surface: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val participant = person.participant
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 68.dp)
            .padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
    ) {
        PersonAvatar(participant.name, person.state, surface)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            NameLine(
                name = participant.name,
                isSelf = participant.id == room.selfId,
                isHost = participant.id == room.room.hostId,
                isFriend = room.isFriend(participant),
                isMuted = participant.isMuted,
            )
            Text(
                text = person.stateText(),
                style = MaterialTheme.typography.bodyMedium,
                color = person.state.textColor(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // What the room watches is already told once for everyone.
            participant.otherContent?.takeIf { participant.isConnected }?.let {
                Text(
                    text = it.episodeAndTitle(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (position != null) {
            Text(position, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        }
        Icon(
            imageVector = Icons.Outlined.MoreVert,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun NameLine(name: String, isSelf: Boolean, isHost: Boolean, isFriend: Boolean, isMuted: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (isFriend) {
            NameIcon(
                icon = Icons.Filled.Favorite,
                description = stringResource(TLMR.strings.watch_party_friend),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        if (isMuted) {
            NameIcon(
                icon = Icons.AutoMirrored.Outlined.VolumeOff,
                description = stringResource(TLMR.strings.watch_party_muted),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isHost) PartyTag(stringResource(TLMR.strings.watch_party_host))
        if (isSelf) PartyTag(stringResource(TLMR.strings.watch_party_you))
    }
}

@Composable
private fun NameIcon(icon: ImageVector, description: String, tint: Color) =
    Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(16.dp))
