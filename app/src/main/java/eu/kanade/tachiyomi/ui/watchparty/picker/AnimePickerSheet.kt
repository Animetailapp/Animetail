package eu.kanade.tachiyomi.ui.watchparty.picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.entries.components.ItemCover
import eu.kanade.tachiyomi.data.watchparty.episode.PartyAnime
import eu.kanade.tachiyomi.ui.watchparty.components.PartySheet
import eu.kanade.tachiyomi.ui.watchparty.components.PartySheetFrame
import eu.kanade.tachiyomi.ui.watchparty.components.SheetHeader
import eu.kanade.tachiyomi.ui.watchparty.components.isWideSheet
import eu.kanade.tachiyomi.ui.watchparty.components.partyText
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

internal enum class PickerSource(val icon: ImageVector, val text: StringResource) {
    Recent(Icons.Outlined.History, TLMR.strings.watch_party_from_history),
    Library(Icons.Outlined.CollectionsBookmark, TLMR.strings.watch_party_from_library),
    Search(Icons.Outlined.Search, TLMR.strings.watch_party_from_search),
}

/**
 * Chooses an anime from what the user was watching, from the library or from the sources.
 *
 * @param subtitle what to choose, for whoever has to find something in particular.
 * @param query what to look for right away, in [PickerSource.Search].
 * @param onOpenFullSearch goes to the search of the app. Null where the room wouldn't find out what is chosen there.
 */
@Composable
internal fun AnimePickerSheet(
    title: String,
    onDismiss: () -> Unit,
    onPick: (PartyAnime) -> Unit,
    startsAt: PickerSource = PickerSource.Recent,
    query: String = "",
    subtitle: String? = null,
    onOpenFullSearch: ((query: String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val state =
        rememberAnimePickerState(context.appGraph.partyLibrary, context.appGraph.partyEpisodeFinder, startsAt, query)
    val results = @Composable { modifier: Modifier ->
        when (state.source) {
            PickerSource.Recent -> RecentResults(state, onPick, modifier)
            PickerSource.Library -> LibraryResults(state, onPick, modifier)
            PickerSource.Search -> SearchResults(state, onPick, onOpenFullSearch, modifier)
        }
    }
    if (isWideSheet()) {
        WidePicker(title, subtitle, state, onDismiss, results)
        return
    }
    PartySheet(title, onDismiss, subtitle, isScrollable = false) {
        SourceTabs(state.source, state::show)
        SearchField(state)
        // The same in the three of them, so the sheet doesn't jump when changing.
        val height = LocalConfiguration.current.screenHeightDp.dp * RESULTS_SHARE
        results(Modifier.fillMaxWidth().weight(1f, fill = false).height(height))
    }
}

/** Lying on its side, the titles take the whole height and what narrows them down stays beside. */
@Composable
private fun WidePicker(
    title: String,
    subtitle: String?,
    state: AnimePickerState,
    onDismiss: () -> Unit,
    results: @Composable (Modifier) -> Unit,
) {
    PartySheetFrame(onDismiss, maxWidth = WIDE_PICKER) {
        Row(
            modifier = Modifier.fillMaxSize().padding(MaterialTheme.padding.medium),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
        ) {
            Column(
                modifier = Modifier.width(SIDE_WIDTH).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                SheetHeader(title, onDismiss, subtitle)
                SearchField(state)
                PickerSource.entries.forEach { source ->
                    SourceItem(source, isSelected = source == state.source, onClick = { state.show(source) })
                }
            }
            results(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun SourceItem(source: PickerSource, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        selected = isSelected,
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = if (isSelected) colors.secondaryContainer else Color.Transparent,
        contentColor = if (isSelected) colors.onSecondaryContainer else colors.onSurfaceVariant,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = MaterialTheme.padding.medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.mediumSmall),
        ) {
            Icon(source.icon, contentDescription = null, Modifier.size(20.dp))
            Text(stringResource(source.text), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun SourceTabs(selected: PickerSource, onSelect: (PickerSource) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        PickerSource.entries.forEachIndexed { index, source ->
            SegmentedButton(
                selected = source == selected,
                onClick = { onSelect(source) },
                shape = SegmentedButtonDefaults.itemShape(index, PickerSource.entries.size),
                icon = {
                    Icon(source.icon, contentDescription = null, Modifier.size(SegmentedButtonDefaults.IconSize))
                },
                label = { Text(stringResource(source.text), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

@Composable
private fun SearchField(state: AnimePickerState) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = state.query,
        onValueChange = state::write,
        placeholder = {
            val isSearch = state.source == PickerSource.Search
            Text(
                stringResource(
                    if (isSearch) TLMR.strings.watch_party_search_title else TLMR.strings.watch_party_filter_title,
                ),
            )
        },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        trailingIcon = {
            if (state.query.isNotEmpty()) {
                IconButton(onClick = { state.write("") }) {
                    Icon(Icons.Outlined.Close, stringResource(MR.strings.action_reset))
                }
            }
        },
        textStyle = MaterialTheme.typography.bodyLarge,
        singleLine = true,
        shape = MaterialTheme.shapes.large,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                focus.clearFocus()
                state.search()
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** An anime with what tells it apart from others with the same title. */
@Composable
internal fun AnimeRow(anime: PartyAnime, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
    ) {
        ItemCover.Book(anime.cover, Modifier.width(48.dp), shape = MaterialTheme.shapes.small)
        Column(Modifier.weight(1f)) {
            Text(
                text = anime.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val next = anime.nextEpisode?.let { stringResource(TLMR.strings.watch_party_next_episode, it.partyText()) }
            Text(
                text = listOfNotNull(next, anime.sourceName).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private const val RESULTS_SHARE = .55f
private val WIDE_PICKER = 760.dp
private val SIDE_WIDTH = 260.dp
