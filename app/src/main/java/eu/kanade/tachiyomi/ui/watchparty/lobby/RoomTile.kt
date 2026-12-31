package eu.kanade.tachiyomi.ui.watchparty.lobby

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.tachiyomi.data.watchparty.open.LobbyRoom
import eu.kanade.tachiyomi.ui.watchparty.components.CardShape
import eu.kanade.tachiyomi.ui.watchparty.components.CoverShade
import eu.kanade.tachiyomi.ui.watchparty.components.ParticipantAvatar
import eu.kanade.tachiyomi.ui.watchparty.components.rememberFoundCover
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** A room by its cover, for several in each line. What doesn't fit is in its details. */
@Composable
internal fun RoomTile(
    room: LobbyRoom,
    isCompact: Boolean,
    onJoin: () -> Unit,
    onDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val search = rememberFoundCover(room.anime)
    Surface(
        modifier = modifier,
        shape = if (isCompact) MaterialTheme.shapes.large else CardShape,
        color = colors.surfaceContainer,
        border = BorderStroke(1.5.dp, colors.primary).takeIf { room.friend != null },
    ) {
        Column(
            modifier = Modifier.combinedClickable(
                onClick = if (room.isFull) onDetails else onJoin,
                onLongClickLabel = stringResource(TLMR.strings.watch_party_see_details),
                onLongClick = onDetails,
            ),
        ) {
            Box(Modifier.fillMaxWidth().aspectRatio(ItemCover.Book.ratio)) {
                RoomPoster(
                    room = room,
                    cover = search.cover,
                    isLoading = room.isAsking || search.isSearching,
                    avatarSize = if (isCompact) 48.dp else 72.dp,
                    modifier = Modifier.matchParentSize(),
                )
                if (isCompact) {
                    CompactFacts(room, Modifier.align(Alignment.TopStart))
                } else {
                    RoomBadge(room, Modifier.align(Alignment.TopStart).padding(MaterialTheme.padding.small))
                }
                TitleOverCover(
                    room = room,
                    isCompact = isCompact,
                    hasCover = search.cover != null,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
            if (!isCompact) {
                Column(
                    // Those of the same line end at the same height.
                    modifier = Modifier.fillMaxHeight().padding(MaterialTheme.padding.mediumSmall),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    TileHost(room, Modifier.padding(bottom = MaterialTheme.padding.mediumSmall))
                    Button(
                        onClick = onJoin,
                        enabled = !room.isFull,
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = MaterialTheme.padding.small),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val text = if (room.isFull) TLMR.strings.watch_party_full else TLMR.strings.watch_party_enter
                        Text(stringResource(text))
                    }
                }
            }
        }
    }
}

/** Who is there, with how many of them there are below the name. */
@Composable
private fun TileHost(room: LobbyRoom, modifier: Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ParticipantAvatar(room.host ?: room.name, size = 36.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = room.shortOwner,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            RoomFacts(room, isShort = true)
        }
    }
}

/** Most of the rooms are named after their host, and in a part of the width of a phone only one of both fits. */
private val LobbyRoom.shortOwner: String
    get() = host?.takeIf { it in name || listing?.title == null } ?: name

/** Whether it's playing on one side, and on the other how many people there are and what it takes to enter. */
@Composable
private fun CompactFacts(room: LobbyRoom, modifier: Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        room.status()?.let { (icon, text) ->
            OverCover { Icon(icon, stringResource(text), Modifier.size(COMPACT_ICON)) }
        }
        // One of the same network that isn't in the list tells nothing else.
        if (room.friend == null && !room.needsPassword && room.listing == null) return@Row
        OverCover {
            if (room.friend != null) {
                val text = stringResource(TLMR.strings.watch_party_room_friend, room.friend.name)
                Icon(Icons.Filled.Favorite, text, Modifier.size(COMPACT_ICON))
            }
            if (room.needsPassword) {
                val text = stringResource(TLMR.strings.watch_party_with_password)
                Icon(Icons.Outlined.Lock, text, Modifier.size(COMPACT_ICON))
            }
            room.listing?.let {
                Icon(Icons.Outlined.Group, contentDescription = null, Modifier.size(COMPACT_ICON))
                Text("${it.people}/${it.places}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** Dark in both themes, to be told apart from any cover. */
@Composable
private fun OverCover(content: @Composable RowScope.() -> Unit) {
    Surface(shape = CircleShape, color = Color.Black.copy(alpha = .6f), contentColor = Color.White) {
        Row(
            modifier = Modifier.heightIn(min = 24.dp).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
            content = content,
        )
    }
}

/** @param hasCover without one there is nothing to darken behind the text. */
@Composable
private fun TitleOverCover(room: LobbyRoom, isCompact: Boolean, hasCover: Boolean, modifier: Modifier) {
    val typography = MaterialTheme.typography
    val color = if (hasCover) Color.White else MaterialTheme.colorScheme.onSurface
    val side = if (isCompact) 10.dp else MaterialTheme.padding.mediumSmall
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (hasCover) Modifier.background(CoverShade) else Modifier)
            .padding(start = side, end = side, top = MaterialTheme.padding.extraLarge, bottom = side),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = room.title,
            style = if (isCompact) typography.labelLarge else typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val episode = room.listing?.episodeText()
        // The extended one has its host below.
        val owner = room.shortOwner.takeIf { isCompact && it !in room.title }
        listOfNotNull(episode, owner).forEach {
            Text(
                text = it,
                style = if (isCompact) typography.labelSmall else typography.labelMedium,
                color = color.copy(alpha = .85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val COMPACT_ICON = 14.dp
