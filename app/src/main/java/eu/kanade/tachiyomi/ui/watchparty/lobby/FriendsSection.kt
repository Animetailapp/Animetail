package eu.kanade.tachiyomi.ui.watchparty.lobby

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.friends.Friend
import eu.kanade.tachiyomi.data.watchparty.open.OpenRoom
import eu.kanade.tachiyomi.ui.watchparty.components.ActionRow
import eu.kanade.tachiyomi.ui.watchparty.components.IconBadge
import eu.kanade.tachiyomi.ui.watchparty.components.ParticipantAvatar
import eu.kanade.tachiyomi.ui.watchparty.components.PartyCard
import eu.kanade.tachiyomi.ui.watchparty.components.PartySheet
import eu.kanade.tachiyomi.ui.watchparty.components.PartyTag
import eu.kanade.tachiyomi.ui.watchparty.components.SectionTitle
import eu.kanade.tachiyomi.ui.watchparty.room.StepText
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The friends of the user, first those with a room to enter.
 *
 * @param canInvite whether an invitation reaches them by itself.
 * @param rooms the open ones, which tell whose they are.
 */
@Composable
internal fun FriendsSection(
    friends: List<Friend>,
    canInvite: Boolean,
    rooms: List<OpenRoom>,
    onJoin: (OpenRoom) -> Unit,
    onCreateTogether: (Friend) -> Unit,
    onRemove: (Friend) -> Unit,
    modifier: Modifier = Modifier,
) {
    var openedKey by rememberSaveable { mutableStateOf<String?>(null) }
    val roomsByFriend = rooms.mapNotNull { room -> room.friend?.let { it.key to room } }.toMap()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall)) {
        SectionTitle(stringResource(TLMR.strings.watch_party_friends))
        if (friends.isEmpty()) {
            NoFriends()
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
                items(friends.sortedBy { it.key !in roomsByFriend }, key = Friend::key) { friend ->
                    FriendBubble(friend.name, hasRoom = friend.key in roomsByFriend) { openedKey = friend.key }
                }
            }
        }
    }
    friends.find { it.key == openedKey }?.let { friend ->
        FriendSheet(
            friend = friend,
            canInvite = canInvite,
            room = roomsByFriend[friend.key],
            onDismiss = { openedKey = null },
            onJoin = {
                openedKey = null
                onJoin(it)
            },
            onCreateTogether = {
                openedKey = null
                onCreateTogether(friend)
            },
            onRemove = {
                openedKey = null
                onRemove(friend)
            },
        )
    }
}

@Composable
private fun NoFriends() {
    PartyCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
        ) {
            IconBadge(Icons.Outlined.PersonAdd)
            StepText(stringResource(TLMR.strings.watch_party_friends_empty), Modifier.weight(1f))
        }
    }
}

/** With a ring around those who have a room open. */
@Composable
private fun FriendBubble(name: String, hasRoom: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val ring = if (hasRoom) listOf(colors.primary, colors.tertiary) else List(2) { colors.outlineVariant }
    Column(
        modifier = Modifier
            .width(80.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = MaterialTheme.padding.extraSmall),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
    ) {
        Box(contentAlignment = Alignment.BottomCenter) {
            ParticipantAvatar(
                name = name,
                size = 56.dp,
                modifier = Modifier
                    .border(if (hasRoom) 3.dp else 1.dp, Brush.linearGradient(ring), CircleShape)
                    .padding(5.dp),
            )
            if (hasRoom) PartyTag(stringResource(TLMR.strings.watch_party_friend_in_room))
        }
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun FriendSheet(
    friend: Friend,
    canInvite: Boolean,
    room: OpenRoom?,
    onDismiss: () -> Unit,
    onJoin: (OpenRoom) -> Unit,
    onCreateTogether: () -> Unit,
    onRemove: () -> Unit,
) {
    PartySheet(
        title = friend.name,
        subtitle = room?.listing?.watchedText() ?: stringResource(TLMR.strings.watch_party_friend_no_room),
        onDismissRequest = onDismiss,
    ) {
        if (room != null) {
            Button(onClick = { onJoin(room) }, enabled = !room.listing.isFull, modifier = Modifier.fillMaxWidth()) {
                val isFull = room.listing.isFull
                Text(stringResource(if (isFull) TLMR.strings.watch_party_full else TLMR.strings.watch_party_enter_room))
            }
        }
        if (canInvite) {
            ActionRow(
                icon = Icons.Outlined.GroupAdd,
                title = stringResource(TLMR.strings.watch_party_create_together),
                summary = stringResource(TLMR.strings.watch_party_create_together_summary),
                onClick = onCreateTogether,
            )
        } else {
            StepText(stringResource(TLMR.strings.watch_party_invite_friends_needs_public))
        }
        ActionRow(
            icon = Icons.Outlined.PersonRemove,
            title = stringResource(TLMR.strings.watch_party_remove_friend),
            summary = stringResource(TLMR.strings.watch_party_remove_friend_summary),
            onClick = onRemove,
            tint = MaterialTheme.colorScheme.error,
        )
    }
}
