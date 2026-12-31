package eu.kanade.tachiyomi.ui.watchparty.lobby

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.data.watchparty.open.RoomFilter
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Which of the rooms are shown.
 *
 * @param counts how many rooms each filter leaves.
 */
@Composable
internal fun OpenRoomFilters(
    filter: RoomFilter,
    onFilter: (RoomFilter) -> Unit,
    counts: Map<RoomFilter, Int>,
    query: String,
    onQuery: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
        QueryField(query, onQuery)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            RoomFilter.entries.forEach {
                FilterChip(
                    selected = it == filter,
                    onClick = { onFilter(it) },
                    shape = CircleShape,
                    label = { Text("${stringResource(it.text)} · ${counts[it] ?: 0}") },
                )
            }
        }
    }
}

@Composable
private fun QueryField(query: String, onQuery: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        placeholder = { Text(stringResource(TLMR.strings.watch_party_filter_query)) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQuery("") }) {
                    Icon(Icons.Outlined.Close, stringResource(MR.strings.action_reset))
                }
            }
        },
        textStyle = MaterialTheme.typography.bodyLarge,
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    )
}

private val RoomFilter.text: StringResource
    get() = when (this) {
        RoomFilter.All -> TLMR.strings.watch_party_filter_all
        RoomFilter.Nearby -> TLMR.strings.watch_party_on_your_network
        RoomFilter.Friends -> TLMR.strings.watch_party_friends
        RoomFilter.WithPlaces -> TLMR.strings.watch_party_filter_places
        RoomFilter.Watching -> TLMR.strings.watch_party_filter_watching
        RoomFilter.WithoutPassword -> TLMR.strings.watch_party_without_password
    }
