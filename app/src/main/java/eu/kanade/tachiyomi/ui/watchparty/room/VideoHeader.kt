package eu.kanade.tachiyomi.ui.watchparty.room

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.tachiyomi.data.watchparty.WatchPartyState
import eu.kanade.tachiyomi.data.watchparty.episode.PartyEpisode
import eu.kanade.tachiyomi.data.watchparty.episode.localAnimeId
import eu.kanade.tachiyomi.data.watchparty.room.PlannedAnime
import eu.kanade.tachiyomi.data.watchparty.room.WatchedContent
import eu.kanade.tachiyomi.data.watchparty.room.fullTitle
import eu.kanade.tachiyomi.ui.watchparty.components.InfoPill
import eu.kanade.tachiyomi.ui.watchparty.components.asPlayerTime
import eu.kanade.tachiyomi.ui.watchparty.components.episodeText
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.domain.entries.anime.model.AnimeCover
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

internal fun PartyEpisode.cover(): AnimeCover? = when (this) {
    is PartyEpisode.Found -> cover
    is PartyEpisode.Planned -> cover
    is PartyEpisode.MissingEpisode -> cover
    else -> null
}

/** The same look as the details of an anime. */
@Composable
internal fun BoxScope.Backdrop(cover: AnimeCover) {
    val surface = MaterialTheme.colorScheme.surfaceContainer
    AsyncImage(
        model = cover,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .matchParentSize()
            .drawWithContent {
                drawContent()
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, surface)))
            }
            .blur(4.dp)
            .alpha(BACKDROP_ALPHA),
    )
}

@Composable
internal fun WatchedEpisode(state: WatchPartyState.InRoom, content: WatchedContent) {
    VideoHeader(
        episode = state.episode,
        caption = if (state.isHost) {
            stringResource(TLMR.strings.watch_party_you_play)
        } else {
            stringResource(TLMR.strings.watch_party_host_plays, state.hostName)
        },
        title = content.fullTitle(),
        subtitle = content.episodeText(),
        hasSource = state.shownSource != null,
    )
}

@Composable
internal fun PlannedVideo(state: WatchPartyState.InRoom, planned: PlannedAnime) {
    VideoHeader(
        episode = state.episode,
        caption = stringResource(TLMR.strings.watch_party_up_next),
        title = planned.fullTitle(),
        subtitle = stringResource(TLMR.strings.watch_party_episode_pending),
        hasSource = state.shownSource != null,
    )
}

private val WatchPartyState.InRoom.shownSource: String?
    get() {
        val content = room.content
        val source = when {
            isReconnecting -> null

            content == null -> room.planned?.sourceName

            // A guest who has it sees both sources below, see [WatchTogether].
            isHost || episode !is PartyEpisode.Found -> content.sourceName

            else -> null
        }
        // Syncplay has no room for it.
        return source?.takeIf(String::isNotEmpty)
    }

/** Where the video comes from, in the corner of the card. */
@Composable
internal fun BoxScope.SourcePill(state: WatchPartyState.InRoom) {
    val source = state.shownSource ?: return
    InfoPill(
        icon = Icons.Outlined.Extension,
        text = source,
        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).widthIn(max = MAX_SOURCE_WIDTH),
        textStyle = MaterialTheme.typography.labelSmall,
    )
}

/**
 * Its cover and its title open the anime, when it's in this device.
 *
 * @param hasSource whether [SourcePill] is over the top of it.
 */
@Composable
private fun VideoHeader(
    episode: PartyEpisode,
    caption: String,
    title: String,
    subtitle: String,
    hasSource: Boolean,
) {
    val navigator = LocalNavigator.current
    val animeId = episode.localAnimeId
    val openLabel = stringResource(TLMR.strings.watch_party_see_details)
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = animeId != null, onClickLabel = openLabel) {
                animeId?.let { navigator.push(AnimeRoute(it)) }
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
    ) {
        VideoCover(episode.cover())
        Column(
            modifier = Modifier
                .weight(1f)
                // The same on both sides: a long title doesn't reach the source, and any other stays centered.
                .padding(vertical = if (hasSource) SOURCE_ROOM else 0.dp),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
        ) {
            Text(
                text = caption,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (episode is PartyEpisode.Found) DownloadedMark(episode)
            if (animeId != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = openLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun VideoCover(cover: AnimeCover?, width: Dp = COVER_WIDTH) {
    if (cover != null) {
        ItemCover.Book(cover, Modifier.width(width), shape = MaterialTheme.shapes.medium)
        return
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.width(width).aspectRatio(ItemCover.Book.ratio),
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Movie, contentDescription = null) }
    }
}

@Composable
internal fun RoomProgress(state: WatchPartyState.InRoom, content: WatchedContent) {
    val playback = state.room.playback ?: return
    val duration = content.durationMillis?.takeIf { it > 0 } ?: return
    val hostMillis = rememberHostMillis(state.hostClockOffsetMillis).value ?: return
    val position = playback.positionAt(hostMillis).coerceIn(0, duration)
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall)) {
        LinearProgressIndicator(progress = { position.toFloat() / duration }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            val style = MaterialTheme.typography.labelMedium
            val color = MaterialTheme.colorScheme.onSurfaceVariant
            Text(position.asPlayerTime(), style = style, color = color)
            if (!playback.isPlaying) {
                Text(stringResource(TLMR.strings.watch_party_status_paused), style = style, color = color)
            }
            Text(duration.asPlayerTime(), style = style, color = color)
        }
    }
}

private val COVER_WIDTH = 104.dp
private val MAX_SOURCE_WIDTH = 180.dp
private val SOURCE_ROOM = 16.dp
private const val BACKDROP_ALPHA = .25f
