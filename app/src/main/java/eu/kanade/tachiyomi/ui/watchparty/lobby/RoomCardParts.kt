package eu.kanade.tachiyomi.ui.watchparty.lobby

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.data.watchparty.open.LobbyRoom
import eu.kanade.tachiyomi.data.watchparty.open.RoomListing
import eu.kanade.tachiyomi.ui.watchparty.components.ParticipantAvatar
import tachiyomi.domain.entries.anime.model.AnimeCover
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** The cover of what it watches, or who is waiting while it has nothing. Fills [modifier]. */
@Composable
internal fun RoomPoster(
    room: LobbyRoom,
    cover: AnimeCover?,
    isLoading: Boolean,
    avatarSize: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.background(colors.surfaceContainerHighest), contentAlignment = Alignment.Center) {
        when {
            cover != null -> AsyncImage(
                model = cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )

            isLoading -> LoadingLine(Modifier.matchParentSize(), RectangleShape)

            room.anime != null -> Icon(Icons.Outlined.Movie, contentDescription = null, tint = colors.onSurfaceVariant)

            else -> {
                ParticipantAvatar(room.host ?: room.name, size = avatarSize)
            }
        }
    }
}

/** Takes the place of what is still arriving. */
@Composable
internal fun LoadingLine(modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.small) {
    val alpha by rememberInfiniteTransition().animateFloat(
        initialValue = .08f,
        targetValue = .2f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 800), RepeatMode.Reverse),
    )
    val color = MaterialTheme.colorScheme.onSurface
    // Read while drawing, so that it doesn't compose the card again in each frame.
    Spacer(modifier.clip(shape).drawBehind { drawRect(color, alpha = alpha) })
}

/** Colors the card like the cover, faint enough to read over it. */
@Composable
internal fun RoomBackdrop(cover: AnimeCover?, modifier: Modifier = Modifier) {
    if (cover == null) return
    AsyncImage(
        model = cover,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.clipToBounds().blur(28.dp).alpha(BACKDROP_ALPHA),
    )
}

/** What the room is doing now, over the color of what it means. */
@Composable
internal fun RoomBadge(room: LobbyRoom, modifier: Modifier = Modifier) {
    val (icon, status) = room.status() ?: return
    val colors = MaterialTheme.colorScheme
    val isWatching = room.listing?.episode != null
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = if (isWatching) colors.primaryContainer else colors.surfaceContainerHighest,
        contentColor = if (isWatching) colors.onPrimaryContainer else colors.onSurfaceVariant,
    ) {
        IconText(
            icon = icon,
            text = stringResource(status),
            color = LocalContentColor.current,
            modifier = Modifier.padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        )
    }
}

/** The same in a line of text, with the episode first. */
@Composable
internal fun RoomStatus(room: LobbyRoom) {
    val (icon, status) = room.status() ?: return
    IconText(
        icon = icon,
        text = listOfNotNull(room.listing?.episodeText(), stringResource(status)).joinToString(" · "),
        color = MaterialTheme.colorScheme.primary,
    )
}

internal fun LobbyRoom.status(): Pair<ImageVector, StringResource>? = when {
    listing == null -> null
    listing.title == null -> Icons.Outlined.Search to TLMR.strings.watch_party_choosing
    listing.episode == null -> Icons.Outlined.Movie to TLMR.strings.watch_party_room_planned
    isPlaying == true -> Icons.Filled.PlayArrow to TLMR.strings.watch_party_status_playing
    isPlaying == false -> Icons.Filled.Pause to TLMR.strings.watch_party_status_paused
    else -> Icons.Filled.PlayArrow to TLMR.strings.watch_party_room_watching
}

/** Whose room it is, with a heart when it's of a friend. */
@Composable
internal fun RoomOwner(room: LobbyRoom) {
    val owner = room.owner
    if (room.friend != null) {
        val text = owner ?: stringResource(TLMR.strings.watch_party_room_friend, room.friend.name)
        IconText(Icons.Filled.Favorite, text, MaterialTheme.colorScheme.primary)
    } else if (owner != null) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ParticipantAvatar(room.host ?: room.name, size = 20.dp)
            Text(
                text = owner,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** @param isShort leaves only the icons of what is clear without words. */
@Composable
internal fun RoomFacts(room: LobbyRoom, isShort: Boolean = false) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        room.listing?.let {
            val people = if (isShort) {
                "${it.people}/${it.places}"
            } else {
                stringResource(TLMR.strings.watch_party_places_taken, it.people, it.places)
            }
            IconText(Icons.Outlined.Group, people, color)
        }
        val facts = buildList {
            if (room.isNearby) add(Icons.Outlined.Wifi to stringResource(TLMR.strings.watch_party_on_your_network))
            if (room.needsPassword) add(Icons.Outlined.Lock to stringResource(TLMR.strings.watch_party_with_password))
        }
        if (isShort && room.friend != null) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = stringResource(TLMR.strings.watch_party_room_friend, room.friend.name),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(FACT_ICON),
            )
        }
        facts.forEach { (icon, text) ->
            if (isShort) Icon(icon, text, Modifier.size(FACT_ICON), tint = color) else IconText(icon, text, color)
        }
    }
}

@Composable
private fun IconText(icon: ImageVector, text: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
    ) {
        Icon(icon, contentDescription = null, Modifier.size(FACT_ICON), tint = color)
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun RoomListing.watchedText(): String =
    title?.let { listOfNotNull(it, episodeText()).joinToString(" · ") }
        ?: stringResource(TLMR.strings.watch_party_choosing)

@Composable
internal fun RoomListing.episodeText(): String? {
    val episode = episode ?: return null
    val isNumber = episode.toDoubleOrNull() != null
    return if (isNumber) stringResource(TLMR.strings.watch_party_episode, episode) else episode
}

@Composable
internal fun RoomMenu(onDetails: (() -> Unit)?, onHide: (() -> Unit)?, modifier: Modifier = Modifier) {
    if (onDetails == null && onHide == null) return
    var isOpen by remember { mutableStateOf(false) }
    Box(modifier) {
        IconButton(onClick = { isOpen = true }) {
            Icon(Icons.Outlined.MoreVert, stringResource(MR.strings.action_menu_overflow_description))
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            if (onDetails != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(TLMR.strings.watch_party_see_details)) },
                    onClick = {
                        isOpen = false
                        onDetails()
                    },
                )
            }
            if (onHide != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(TLMR.strings.watch_party_hide_room)) },
                    onClick = {
                        isOpen = false
                        onHide()
                    },
                )
            }
        }
    }
}

private val FACT_ICON = 16.dp
private const val BACKDROP_ALPHA = .22f
