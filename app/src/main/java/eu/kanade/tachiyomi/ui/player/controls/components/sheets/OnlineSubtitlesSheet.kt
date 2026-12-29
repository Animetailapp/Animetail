package eu.kanade.tachiyomi.ui.player.controls.components.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.player.components.ExposedTextDropDownMenu
import eu.kanade.presentation.player.components.PlayerSheet
import eu.kanade.presentation.player.components.WyzieKeySetup
import eu.kanade.tachiyomi.data.subtitle.AnimeIds
import eu.kanade.tachiyomi.data.subtitle.OnlineSubtitles
import eu.kanade.tachiyomi.data.subtitle.SubtitleException
import eu.kanade.tachiyomi.data.subtitle.SubtitleQuery
import eu.kanade.tachiyomi.data.subtitle.SubtitleResult
import eu.kanade.tachiyomi.data.subtitle.SubtitleSearch
import eu.kanade.tachiyomi.data.subtitle.WyzieSubtitleProvider
import kotlinx.collections.immutable.toImmutableList
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/**
 * @property query null while the search to start from is being prepared.
 * @property search null until the first search is done.
 * @property downloading the picked result, until it is shown.
 */
@Immutable
data class OnlineSubtitlesState(
    val hasProviders: Boolean = true,
    val query: SubtitleQuery? = null,
    val isSearching: Boolean = false,
    val search: SubtitleSearch? = null,
    val downloading: SubtitleResult? = null,
    val downloadFailure: SubtitleSearch.Failure? = null,
)

@Composable
fun OnlineSubtitlesSheet(
    state: OnlineSubtitlesState,
    onSearch: (SubtitleQuery) -> Unit,
    onPick: (SubtitleResult) -> Unit,
    onKeySaved: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissRequest: () -> Unit,
    dismissSheet: Boolean,
) {
    PlayerSheet(onDismissRequest, dismissEvent = dismissSheet) {
        LazyColumn(modifier = Modifier.fillMaxWidth().imePadding()) {
            item { TrackSheetTitle(title = stringResource(TLMR.strings.online_subtitles)) }
            if (!state.hasProviders) {
                item { KeySetup(onKeySaved, onOpenSettings) }
                return@LazyColumn
            }
            val query = state.query
            if (query == null) {
                item { Loading() }
                return@LazyColumn
            }
            item { SearchFields(query, onSearch) }
            items(listOfNotNull(state.downloadFailure) + state.search?.failures.orEmpty()) { failure ->
                Message(
                    text = "${failure.provider}: ${stringResource(failure.reason.message)}",
                    isError = true,
                )
            }
            val isWyzieKeyRefused = state.search?.failures.orEmpty().any {
                it.provider == WyzieSubtitleProvider.NAME && it.reason == SubtitleException.Reason.INVALID_KEY
            }
            if (isWyzieKeyRefused) item { WyzieKeySetup(Modifier.padding(MaterialTheme.padding.medium), onKeySaved) }
            when {
                state.isSearching -> item { Loading() }

                state.search?.results?.isEmpty() == true -> item {
                    Message(stringResource(TLMR.strings.online_subtitles_none_found))
                }

                else -> items(state.search?.results.orEmpty()) { result ->
                    ResultRow(
                        result = result,
                        isDownloading = result == state.downloading,
                        onClick = { onPick(result) },
                        enabled = state.downloading == null,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchFields(query: SubtitleQuery, onSearch: (SubtitleQuery) -> Unit) {
    val focusManager = LocalFocusManager.current
    var title by remember(query) { mutableStateOf(query.title) }
    var season by remember(query) { mutableStateOf(query.season?.toString().orEmpty()) }
    var episode by remember(query) { mutableStateOf(query.episode?.toString().orEmpty()) }

    fun search(languages: List<String> = query.languages) {
        if (title.isBlank()) return
        focusManager.clearFocus()
        val seasonNumber = season.toIntOrNull()
        onSearch(
            query.copy(
                title = title.trim(),
                season = seasonNumber,
                episode = episode.toIntOrNull(),
                languages = languages,
                // They are of the anime the title was changed from
                ids = if (title.trim() == query.title) query.ids else AnimeIds(),
                isSeasonGuessed = query.isSeasonGuessed && seasonNumber == query.season,
            ),
        )
    }

    Column(
        modifier = Modifier.padding(horizontal = MaterialTheme.padding.medium),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(MR.strings.title)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions { search() },
            trailingIcon = {
                IconButton(onClick = { search() }) {
                    Icon(Icons.Default.Search, contentDescription = stringResource(MR.strings.action_search))
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small)) {
            NumberField(season, { season = it }, TLMR.strings.online_subtitles_season) { search() }
            NumberField(episode, { episode = it }, TLMR.strings.online_subtitles_episode) { search() }
            LanguageField(query.languages, { search(languages = it) }, Modifier.widthIn(max = 200.dp))
        }
    }
}

@Composable
private fun NumberField(value: String, onValueChange: (String) -> Unit, label: StringResource, onSearch: () -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { text -> onValueChange(text.filter(Char::isDigit).take(5)) },
        label = { Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions { onSearch() },
        modifier = Modifier.width(88.dp),
    )
}

/** Offers the languages the search started with together, as preferred, and each one by itself. */
@Composable
private fun LanguageField(languages: List<String>, onSelect: (List<String>) -> Unit, modifier: Modifier = Modifier) {
    val choices = remember {
        (listOf(languages) + OnlineSubtitles.languagesToOffer(languages).map(::listOf)).distinct()
            .associateBy { choice -> choice.joinToString(transform = OnlineSubtitles::languageName) }
    }
    ExposedTextDropDownMenu(
        selectedValue = languages.joinToString(transform = OnlineSubtitles::languageName),
        options = remember(choices) { choices.keys.toImmutableList() },
        label = stringResource(TLMR.strings.online_subtitles_language),
        onValueChangedEvent = { choices[it]?.let(onSelect) },
        modifier = modifier,
    )
}

@Composable
private fun ResultRow(result: SubtitleResult, isDownloading: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val details = listOfNotNull(
        OnlineSubtitles.languageName(result.language),
        result.provider,
        stringResource(TLMR.strings.online_subtitles_hearing_impaired).takeIf { result.hearingImpaired },
        stringResource(TLMR.strings.online_subtitles_machine_translated).takeIf { result.machineTranslated },
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = result.release, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                text = details.joinToString(" - "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isDownloading) CircularProgressIndicator(modifier = Modifier.size(24.dp))
    }
    HorizontalDivider()
}

@Composable
private fun KeySetup(onKeySaved: () -> Unit, onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(MaterialTheme.padding.medium),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WyzieKeySetup(onSaved = onKeySaved)
        TextButton(onClick = onOpenSettings) { Text(stringResource(TLMR.strings.online_subtitles_use_other)) }
    }
}

@Composable
private fun Loading() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(MaterialTheme.padding.large),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun Message(text: String, isError: Boolean = false) {
    Text(
        text = text,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.small),
    )
}

private val SubtitleException.Reason.message: StringResource
    get() = when (this) {
        SubtitleException.Reason.INVALID_KEY -> TLMR.strings.online_subtitles_error_key
        SubtitleException.Reason.INVALID_LOGIN -> TLMR.strings.online_subtitles_error_login
        SubtitleException.Reason.QUOTA -> TLMR.strings.online_subtitles_error_quota
        SubtitleException.Reason.RATE_LIMIT -> TLMR.strings.online_subtitles_error_rate_limit
        SubtitleException.Reason.UNAVAILABLE -> TLMR.strings.online_subtitles_error_unavailable
        SubtitleException.Reason.UNREADABLE_FILE -> TLMR.strings.online_subtitles_error_file
        SubtitleException.Reason.STORAGE -> TLMR.strings.online_subtitles_error_storage
    }
