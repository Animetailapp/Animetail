package eu.kanade.tachiyomi.ui.watchparty.picker

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.tachiyomi.data.watchparty.episode.PartyAnime
import eu.kanade.tachiyomi.ui.watchparty.components.partyText
import mihon.app.di.appGraph
import tachiyomi.presentation.core.components.material.padding

/** What the user was watching lately, each one with the episode that comes next. */
@Composable
internal fun RecentAnimeRow(
    onChoose: (VideoChoice) -> Unit,
    modifier: Modifier = Modifier,
    title: (@Composable () -> Unit)? = null,
) {
    val library = LocalContext.current.appGraph.partyLibrary
    val recents by remember { library.recent() }.collectAsState(emptyList())
    var chosen by remember { mutableStateOf<PartyAnime?>(null) }
    if (recents.isEmpty()) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall)) {
        title?.invoke()
        LazyRow(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall)) {
            items(recents, key = PartyAnime::animeId) { recent -> RecentItem(recent) { chosen = recent } }
        }
    }
    chosen?.let { anime ->
        EpisodeChoiceSheet(
            anime = anime,
            onDismiss = { chosen = null },
            onChoose = {
                chosen = null
                onChoose(it)
            },
        )
    }
}

/** The cover says what it is, so its text goes over it. */
@Composable
private fun RecentItem(recent: PartyAnime, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(ITEM_WIDTH)
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        ItemCover.Book(
            recent.cover,
            Modifier.fillMaxWidth().drawWithContent {
                drawContent()
                drawRect(SHADE)
            },
            shape = RectangleShape,
        )
        Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(MaterialTheme.padding.small)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
                .padding(6.dp)
                .size(20.dp),
        )
        Column(Modifier.align(Alignment.BottomStart).padding(MaterialTheme.padding.mediumSmall)) {
            Text(
                text = recent.title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            recent.nextEpisode?.let {
                Text(
                    text = it.partyText(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = .85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val ITEM_WIDTH = 136.dp

/** White text is readable over any cover with it, in both themes. */
private val SHADE = Brush.verticalGradient(.35f to Color.Transparent, 1f to Color.Black.copy(alpha = .85f))
