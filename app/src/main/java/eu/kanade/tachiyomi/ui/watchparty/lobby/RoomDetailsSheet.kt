package eu.kanade.tachiyomi.ui.watchparty.lobby

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.tachiyomi.data.watchparty.open.LobbyRoom
import eu.kanade.tachiyomi.ui.watchparty.components.CardShape
import eu.kanade.tachiyomi.ui.watchparty.components.FactTile
import eu.kanade.tachiyomi.ui.watchparty.components.OptionTile
import eu.kanade.tachiyomi.ui.watchparty.components.TwoPartSheet
import eu.kanade.tachiyomi.ui.watchparty.components.rememberFoundCover
import eu.kanade.tachiyomi.ui.watchparty.room.Options
import eu.kanade.tachiyomi.ui.watchparty.room.StepText
import eu.kanade.tachiyomi.ui.watchparty.servers.nameOfUser
import mihon.core.navigation.GlobalAnimeSearchRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/**
 * All that a room tells before entering, kept up to date while it's open.
 *
 * @param room null once it closed, or can't be found any more.
 */
@Composable
internal fun RoomDetailsSheet(
    room: LobbyRoom?,
    onDismiss: () -> Unit,
    onJoin: (LobbyRoom) -> Unit,
    onHide: () -> Unit,
) {
    var last by remember { mutableStateOf(room) }
    if (room != null) last = room
    val shown = last ?: return
    val isGone = room == null
    TwoPartSheet(
        onDismissRequest = onDismiss,
        title = stringResource(TLMR.strings.watch_party_room_details),
        footer = { EnterButton(shown, isGone, onClick = { onJoin(shown) }) },
        first = { Heading(shown) },
        second = {
            if (isGone) {
                Text(stringResource(TLMR.strings.watch_party_room_gone), color = MaterialTheme.colorScheme.error)
            } else if (shown.listing == null && !shown.isAsking) {
                StepText(stringResource(TLMR.strings.watch_party_room_only_name))
            }
            Facts(shown)
            Actions(shown, onDismiss, onHide)
        },
    )
}

@Composable
private fun Heading(room: LobbyRoom) {
    val search = rememberFoundCover(room.anime)
    Surface(shape = CardShape, color = MaterialTheme.colorScheme.surface) {
        Box {
            RoomBackdrop(search.cover, Modifier.matchParentSize())
            Row(
                modifier = Modifier.fillMaxWidth().padding(MaterialTheme.padding.mediumSmall),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
            ) {
                RoomPoster(
                    room = room,
                    cover = search.cover,
                    isLoading = room.isAsking || search.isSearching,
                    avatarSize = 64.dp,
                    modifier = Modifier
                        .width(COVER_WIDTH)
                        .aspectRatio(ItemCover.Book.ratio)
                        .clip(MaterialTheme.shapes.medium),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                ) {
                    RoomBadge(room)
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                    room.listing?.episodeText()?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    if (room.listing?.title != null) StepText(room.name)
                }
            }
        }
    }
}

@Composable
private fun Facts(room: LobbyRoom) = Options { tile ->
    val host = room.host ?: room.friend?.name
    if (host != null) {
        val friend = room.friend?.let { stringResource(TLMR.strings.watch_party_room_friend, it.name) }
        FactTile(
            icon = Icons.Outlined.Person,
            label = stringResource(TLMR.strings.watch_party_host),
            value = listOfNotNull(host, friend).joinToString("\n"),
            modifier = tile,
        )
    }
    room.listing?.let {
        val taken = stringResource(TLMR.strings.watch_party_places_taken, it.people, it.places)
        val full = stringResource(TLMR.strings.watch_party_full)
        FactTile(
            icon = Icons.Outlined.Group,
            label = stringResource(TLMR.strings.watch_party_tab_people),
            value = if (it.isFull) "$taken\n$full" else taken,
            modifier = tile,
        )
    }
    val network = stringResource(TLMR.strings.watch_party_on_your_network).takeIf { room.isNearby }
    val servers = room.servers.map { it.nameOfUser() }
    FactTile(
        icon = Icons.Outlined.Dns,
        label = stringResource(TLMR.strings.watch_party_person_connection),
        value = (listOfNotNull(network) + servers).joinToString(),
        modifier = tile,
    )
    FactTile(
        icon = if (room.needsPassword) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
        label = stringResource(TLMR.strings.watch_party_way_in),
        value = stringResource(
            if (room.needsPassword) {
                TLMR.strings.watch_party_with_password
            } else {
                TLMR.strings.watch_party_without_password
            },
        ),
        modifier = tile,
    )
}

@Composable
private fun Actions(room: LobbyRoom, onDismiss: () -> Unit, onHide: () -> Unit) = Options { tile ->
    val navigator = LocalNavigator.current
    room.anime?.let { anime ->
        OptionTile(
            icon = Icons.Outlined.TravelExplore,
            text = stringResource(TLMR.strings.watch_party_find_title),
            onClick = {
                onDismiss()
                navigator.push(GlobalAnimeSearchRoute(anime.seriesTitle ?: anime.title))
            },
            modifier = tile,
        )
    }
    OptionTile(Icons.Outlined.VisibilityOff, stringResource(TLMR.strings.watch_party_hide_room), onHide, tile)
}

@Composable
private fun EnterButton(room: LobbyRoom, isGone: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !isGone && !room.isFull,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null)
        Text(
            text = stringResource(
                if (room.isFull) TLMR.strings.watch_party_full else TLMR.strings.watch_party_enter_room,
            ),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = MaterialTheme.padding.small),
        )
    }
}

private val COVER_WIDTH = 104.dp
