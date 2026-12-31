package eu.kanade.tachiyomi.ui.watchparty.lobby

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.watchparty.open.LobbyRoom
import tachiyomi.domain.entries.anime.model.AnimeCover
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The cover from edge to edge, and beside it all there is to know before entering.
 *
 * @param isLoading whether the cover, or even what it watches, may still arrive.
 */
@Composable
internal fun ExtendedRoom(
    room: LobbyRoom,
    cover: AnimeCover?,
    isLoading: Boolean,
    onJoin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        RoomPoster(room, cover, isLoading, avatarSize = 80.dp, Modifier.width(POSTER_WIDTH).fillMaxHeight())
        Column(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = MIN_HEIGHT)
                .padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.mediumSmall),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall)) {
                RoomBadge(room, Modifier.padding(end = MENU_SPACE))
                RoomTitle(room)
                RoomOwner(room)
            }
            Column(
                modifier = Modifier.padding(top = MaterialTheme.padding.small),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
            ) {
                RoomFacts(room)
                Button(onClick = onJoin, enabled = !room.isFull, modifier = Modifier.fillMaxWidth()) {
                    val text = if (room.isFull) TLMR.strings.watch_party_full else TLMR.strings.watch_party_enter
                    Text(stringResource(text))
                }
            }
        }
    }
}

@Composable
private fun RoomTitle(room: LobbyRoom) {
    if (room.isAsking) {
        LoadingLine(Modifier.fillMaxWidth(.8f).height(24.dp))
        LoadingLine(Modifier.fillMaxWidth(.4f).height(16.dp))
        return
    }
    Text(
        text = room.title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    room.listing?.episodeText()?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The same in a line, for when there are many. */
@Composable
internal fun CompactRoom(
    room: LobbyRoom,
    cover: AnimeCover?,
    isLoading: Boolean,
    onJoin: () -> Unit,
    onDetails: (() -> Unit)?,
    onHide: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = MaterialTheme.padding.small, end = MaterialTheme.padding.extraSmall)
            .padding(vertical = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoomPoster(
            room = room,
            cover = cover,
            isLoading = isLoading,
            avatarSize = 34.dp,
            modifier = Modifier.size(48.dp, 68.dp).clip(MaterialTheme.shapes.medium),
        )
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = MaterialTheme.padding.mediumSmall),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = room.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (room.isAsking) LoadingLine(Modifier.fillMaxWidth(.6f).height(16.dp)) else RoomStatus(room)
            RoomFacts(room, isShort = true)
        }
        FilledTonalIconButton(onClick = onJoin, enabled = !room.isFull) {
            val text = if (room.isFull) TLMR.strings.watch_party_full else TLMR.strings.watch_party_enter
            Icon(Icons.AutoMirrored.Outlined.Login, stringResource(text))
        }
        RoomMenu(onDetails, onHide)
    }
}

private val POSTER_WIDTH = 128.dp
private val MIN_HEIGHT = 184.dp

/** What the button of the menu takes from the first line. */
private val MENU_SPACE = 32.dp
