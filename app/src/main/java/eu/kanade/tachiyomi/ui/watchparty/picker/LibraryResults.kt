package eu.kanade.tachiyomi.ui.watchparty.picker

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.category.visualName
import eu.kanade.tachiyomi.data.watchparty.episode.PartyAnime
import eu.kanade.tachiyomi.data.watchparty.episode.ShelfFilter
import eu.kanade.tachiyomi.data.watchparty.episode.ShelfOrder
import eu.kanade.tachiyomi.data.watchparty.episode.ShelfStatus
import eu.kanade.tachiyomi.data.watchparty.episode.StoredAnime
import eu.kanade.tachiyomi.ui.watchparty.components.isWideSheet
import tachiyomi.domain.category.model.Category
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

@Composable
internal fun LibraryResults(state: AnimePickerState, onPick: (PartyAnime) -> Unit, modifier: Modifier) {
    val shelf = state.shelf
    if (shelf == null || shelf.entries.isEmpty()) {
        val text = stringResource(TLMR.strings.watch_party_library_empty)
        return NoResults(text.takeIf { shelf != null }, modifier)
    }
    val entries = state.stored.orEmpty()
    Column(modifier) {
        if (isWideSheet()) {
            ShelfFilters(state.filter, shelf.categories, state::narrow) { OrderChip(state.filter, state::narrow) }
        } else {
            ShelfFilters(state.filter, shelf.categories, state::narrow)
            ShelfSummary(entries.size, state.filter, state::narrow)
        }
        if (entries.isEmpty()) {
            NoResults(stringResource(TLMR.strings.watch_party_search_empty), Modifier.fillMaxWidth().weight(1f))
        } else {
            AnimeGrid(entries, StoredAnime::anime, state.query, Modifier.weight(1f)) { entry ->
                AnimeCard(
                    anime = entry.anime,
                    details = entry.anime.sourceName,
                    onClick = { onPick(entry.anime) },
                    badge = entry.unseenCount.takeIf { it > 0 }?.toString(),
                )
            }
        }
    }
}

@Composable
private fun ShelfFilters(
    filter: ShelfFilter,
    categories: List<Category>,
    onChange: (ShelfFilter) -> Unit,
    order: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        order?.invoke()
        if (categories.size > 1) CategoryChip(filter.categoryId, categories) { onChange(filter.copy(categoryId = it)) }
        STATUS_TEXTS.forEach { (status, text) ->
            val isSelected = status == filter.status
            FilterChip(
                selected = isSelected,
                onClick = { onChange(filter.copy(status = if (isSelected) ShelfStatus.Any else status)) },
                label = { Text(stringResource(text)) },
            )
        }
    }
}

@Composable
private fun CategoryChip(selectedId: Long?, categories: List<Category>, onSelect: (Long?) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    val names = categories.associate { it.id to it.visualName }
    Box {
        FilterChip(
            selected = selectedId != null,
            onClick = { isOpen = true },
            label = {
                Text(
                    text = names[selectedId] ?: stringResource(TLMR.strings.watch_party_category),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 160.dp),
                )
            },
            trailingIcon = { OpensMenuIcon() },
        )
        ChoiceMenu(
            isOpen = isOpen,
            options = listOf(null) + categories.map(Category::id),
            selected = selectedId,
            label = { names[it] ?: stringResource(TLMR.strings.watch_party_all_categories) },
            onSelect = onSelect,
            onDismiss = { isOpen = false },
        )
    }
}

/** Among the filters, where there is no height for a line of its own. */
@Composable
private fun OrderChip(filter: ShelfFilter, onChange: (ShelfFilter) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    Box {
        AssistChip(
            onClick = { isOpen = true },
            label = { Text(stringResource(filter.order.text)) },
            trailingIcon = { OpensMenuIcon() },
        )
        OrderMenu(isOpen, filter, onChange, onDismiss = { isOpen = false })
    }
}

/** How many there are, and in which order. */
@Composable
private fun ShelfSummary(count: Int, filter: ShelfFilter, onChange: (ShelfFilter) -> Unit) {
    var isOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = pluralStringResource(TLMR.plurals.watch_party_titles, count, count),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (filter.isNarrowed) {
            TextButton(onClick = { onChange(ShelfFilter(order = filter.order)) }) {
                Text(stringResource(TLMR.strings.watch_party_clear_filters))
            }
        }
        Spacer(Modifier.weight(1f))
        Box {
            TextButton(onClick = { isOpen = true }) {
                Text(stringResource(filter.order.text))
                OpensMenuIcon()
            }
            OrderMenu(isOpen, filter, onChange, onDismiss = { isOpen = false })
        }
    }
}

@Composable
private fun OrderMenu(isOpen: Boolean, filter: ShelfFilter, onChange: (ShelfFilter) -> Unit, onDismiss: () -> Unit) {
    ChoiceMenu(
        isOpen = isOpen,
        options = ShelfOrder.entries,
        selected = filter.order,
        label = { stringResource(it.text) },
        onSelect = { onChange(filter.copy(order = it)) },
        onDismiss = onDismiss,
    )
}

@Composable
private fun OpensMenuIcon() {
    Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize))
}

@Composable
private fun <T> ChoiceMenu(
    isOpen: Boolean,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    DropdownMenu(expanded = isOpen, onDismissRequest = onDismiss, Modifier.heightIn(max = 320.dp)) {
        options.forEach { option ->
            DropdownMenuItem(
                text = { Text(label(option)) },
                trailingIcon = { if (option == selected) Icon(Icons.Outlined.Check, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onSelect(option)
                },
            )
        }
    }
}

private val ShelfOrder.text: StringResource
    get() = when (this) {
        ShelfOrder.LastSeen -> TLMR.strings.watch_party_order_last_seen
        ShelfOrder.Title -> TLMR.strings.watch_party_order_title
        ShelfOrder.Added -> TLMR.strings.watch_party_order_added
    }

private val STATUS_TEXTS = mapOf(
    ShelfStatus.Started to TLMR.strings.watch_party_status_started,
    ShelfStatus.NotStarted to TLMR.strings.watch_party_status_not_started,
    ShelfStatus.Finished to TLMR.strings.watch_party_status_finished,
    ShelfStatus.Downloaded to TLMR.strings.watch_party_status_downloaded,
)
