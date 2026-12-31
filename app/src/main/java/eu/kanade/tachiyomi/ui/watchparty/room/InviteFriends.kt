package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.data.watchparty.WatchPartyManager
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.friends.Friend
import eu.kanade.tachiyomi.ui.watchparty.components.ParticipantAvatar
import eu.kanade.tachiyomi.ui.watchparty.components.PartyCard
import mihon.app.di.appGraph
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

/** The friends who aren't in the room yet, to call them without looking for them in another app. */
@Composable
internal fun InviteFriends(state: WatchPartyState.InRoom, manager: WatchPartyManager, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val friends by remember { context.appGraph.watchPartyPreferences.friends() }.collectAsState()
    val invited by manager.invitedFriends.collectAsStateWithLifecycle()
    val missing = friends.filterNot(state::hasInside)
    if (missing.isEmpty()) return
    val canInvite = remember { manager.canInviteFriends() }
    var showsAll by rememberSaveable { mutableStateOf(false) }
    PartyCard(modifier, color = MaterialTheme.colorScheme.surface) {
        InviteHeading(
            icon = Icons.Outlined.Favorite,
            title = TLMR.strings.watch_party_your_friends,
            summary = if (canInvite) {
                TLMR.strings.watch_party_invite_friends_help
            } else {
                TLMR.strings.watch_party_invite_friends_needs_public
            },
        )
        if (!canInvite) return@PartyCard
        val shown = if (showsAll || missing.size <= FEW_FRIENDS) missing else missing.take(FEW_FRIENDS)
        shown.forEach { friend ->
            FriendToInvite(friend, isInvited = friend.key in invited, onInvite = { manager.inviteFriend(friend) })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (shown.size < missing.size) {
                TextButton(onClick = { showsAll = true }) {
                    Text(stringResource(TLMR.strings.watch_party_show_everyone))
                }
            }
            val uninvited = missing.filterNot { it.key in invited }
            if (uninvited.size > 1) {
                TextButton(onClick = { uninvited.forEach(manager::inviteFriend) }) {
                    Text(stringResource(TLMR.strings.watch_party_invite_all))
                }
            }
        }
    }
}

/** Once it's sent the button gives way to a note, so nobody wonders whether to tap it again. */
@Composable
private fun FriendToInvite(friend: Friend, isInvited: Boolean, onInvite: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
    ) {
        ParticipantAvatar(friend.name)
        Text(
            text = friend.name,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (isInvited) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, Modifier.size(18.dp), tint = colors.primary)
                Text(
                    text = stringResource(TLMR.strings.watch_party_invited),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                    maxLines = 1,
                )
            }
        } else {
            Button(onClick = onInvite) { Text(stringResource(TLMR.strings.watch_party_invite)) }
        }
    }
}

private const val FEW_FRIENDS = 4
