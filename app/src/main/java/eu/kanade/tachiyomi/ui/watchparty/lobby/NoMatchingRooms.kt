package eu.kanade.tachiyomi.ui.watchparty.lobby

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.data.watchparty.open.RoomFilter
import eu.kanade.tachiyomi.ui.watchparty.components.CardShape
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** There are rooms, but none that [filter] and [query] leave. Says why, and takes back to all of them. */
@Composable
internal fun NoMatchingRooms(filter: RoomFilter, query: String, onShowAll: () -> Unit, modifier: Modifier = Modifier) {
    val isSearch = query.isNotBlank()
    val colors = MaterialTheme.colorScheme
    Surface(modifier.fillMaxWidth(), shape = CardShape, color = colors.surfaceContainer) {
        Column(
            modifier = Modifier.padding(horizontal = MaterialTheme.padding.large, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
        ) {
            val (icon, reason) = if (isSearch) SEARCH else filter.emptyReason
            Surface(shape = CircleShape, color = colors.primaryContainer, contentColor = colors.onPrimaryContainer) {
                Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, Modifier.size(28.dp))
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
            ) {
                Text(
                    text = stringResource(reason, query.trim()),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(if (isSearch) SEARCH_HELP else TLMR.strings.watch_party_empty_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            FilledTonalButton(onClick = onShowAll) {
                Text(stringResource(TLMR.strings.watch_party_show_all_rooms))
            }
        }
    }
}

private val SEARCH = Icons.Outlined.SearchOff to TLMR.strings.watch_party_empty_query
private val SEARCH_HELP = TLMR.strings.watch_party_empty_query_help

private val RoomFilter.emptyReason: Pair<ImageVector, StringResource>
    get() = when (this) {
        RoomFilter.All -> SEARCH
        RoomFilter.Nearby -> Icons.Outlined.Wifi to TLMR.strings.watch_party_empty_nearby
        RoomFilter.Friends -> Icons.Outlined.FavoriteBorder to TLMR.strings.watch_party_empty_friends
        RoomFilter.WithPlaces -> Icons.Outlined.Groups to TLMR.strings.watch_party_empty_places
        RoomFilter.Watching -> Icons.Outlined.Movie to TLMR.strings.watch_party_empty_watching
        RoomFilter.WithoutPassword -> Icons.Outlined.Lock to TLMR.strings.watch_party_empty_password
    }
