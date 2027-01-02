package eu.kanade.tachiyomi.ui.fallback

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.presentation.browse.anime.components.AnimeSourceIcon
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.data.fallback.CrossSourceFallback
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences
import eu.kanade.tachiyomi.util.system.LocaleHelper
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import mihon.core.navigation.LocalNavigator
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.domain.entries.anime.fallback.model.AnimeFallbackMatch
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.source.anime.model.AnimeSource
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.LoadingScreen

/**
 * The fallback sources of one anime ([animeId]) or the global default list (null): a checked,
 * reorderable list of the installed sources, like the migration's source list. Checked sources
 * are tried top to bottom when every video of an episode fails (see [CrossSourceFallback]).
 *
 * An anime uses the default list until one of its sources is changed; unchecking them all turns
 * the fallback off for it.
 */
@Composable
fun FallbackSourcesScreen(animeId: Long?) {
    val navigator = LocalNavigator.current
    val viewModel = assistedMetroViewModel<FallbackSourcesViewModel, FallbackSourcesViewModel.Factory> {
        create(animeId = animeId)
    }
    val state by viewModel.state.collectAsState()

    if (state.isLoading) {
        LoadingScreen()
        return
    }

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(
                    if (animeId == null) {
                        TLMR.strings.pref_cross_source_fallback_sources
                    } else {
                        TLMR.strings.action_fallback_sources
                    },
                ),
                subtitle = state.animeTitle,
                navigateUp = navigator::pop,
                actions = {
                    if (animeId != null) {
                        AppBarActions(
                            persistentListOf(
                                AppBar.Action(
                                    title = stringResource(TLMR.strings.fallback_sources_use_default),
                                    icon = Icons.Outlined.RestartAlt,
                                    onClick = viewModel::useDefault,
                                ),
                                AppBar.Action(
                                    title = stringResource(TLMR.strings.fallback_sources_forget_matches),
                                    icon = Icons.Outlined.LinkOff,
                                    onClick = viewModel::forgetMatches,
                                ),
                            ),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        val lazyListState = rememberLazyListState()
        val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
            // The header is the first item
            viewModel.move(from.index - 1, to.index - 1)
        }

        FastScrollLazyColumn(
            state = lazyListState,
            contentPadding = contentPadding,
        ) {
            item(key = "header") {
                Text(
                    text = headerText(animeId, state),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        horizontal = MaterialTheme.padding.medium,
                        vertical = MaterialTheme.padding.small,
                    ),
                )
            }
            items(items = state.sources, key = { it.id }) { source ->
                ReorderableItem(reorderableState, key = source.id) { isDragging ->
                    val elevation by animateDpAsState(if (isDragging) 4.dp else 0.dp)
                    ElevatedCard(
                        shape = RoundedCornerShape(0.dp),
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = elevation),
                    ) {
                        FallbackSourceItem(
                            source = source,
                            isSelected = source.id in state.selectedIds,
                            match = state.matches[source.id],
                            onSelect = { viewModel.toggle(source.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun headerText(animeId: Long?, state: FallbackSourcesViewModel.State): String {
    val info = stringResource(TLMR.strings.fallback_sources_info)
    val status = when {
        animeId == null -> null
        state.usesDefault && !state.globalEnabled -> stringResource(TLMR.strings.fallback_sources_default_off)
        state.usesDefault -> stringResource(TLMR.strings.fallback_sources_default)
        state.selectedIds.isEmpty() -> stringResource(TLMR.strings.fallback_sources_off)
        else -> null
    }
    return listOfNotNull(info, status).joinToString("\n\n")
}

@AssistedInject
class FallbackSourcesViewModel(
    @Assisted private val animeId: Long?,
    private val sourceManager: AnimeSourceManager,
    private val sourcePreferences: SourcePreferences,
    private val playerPreferences: PlayerPreferences,
    private val crossSourceFallback: CrossSourceFallback,
    private val getAnime: GetAnime,
) : ViewModel() {

    private val mutableState = MutableStateFlow(State())
    val state: StateFlow<State> = mutableState.asStateFlow()

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(animeId: Long?): FallbackSourcesViewModel
    }

    // The anime's own list to save (null for the default list), written one at a time so that a
    // quick series of changes ends with the last one
    private class PendingSave(val sourceIds: List<Long>?)

    private val pendingSave = MutableStateFlow<PendingSave?>(null)

    init {
        viewModelScope.launchIO { load() }
        if (animeId != null) {
            viewModelScope.launchIO {
                pendingSave.filterNotNull().collect { save ->
                    crossSourceFallback.setSourceIds(animeId, save.sourceIds)
                    if (save.sourceIds == null) load()
                }
            }
        }
    }

    private suspend fun load() {
        val anime = animeId?.let { getAnime.await(it) }
        val ownIds = animeId?.let { crossSourceFallback.getSourceIds(it) }
        val selected = ownIds ?: crossSourceFallback.defaultSourceIds()
        val languages = sourcePreferences.enabledLanguages.get()
        val sources = sourceManager.getCatalogueSources()
            .filterIsInstance<AnimeHttpSource>()
            .filter { it.id != anime?.source && (it.lang in languages || it.id in selected) }
            .sortedWith(
                compareBy<AnimeHttpSource> { selected.indexOf(it.id).takeIf { i -> i >= 0 } ?: Int.MAX_VALUE }
                    .thenBy { it.name }
                    .thenBy { it.lang },
            )
            .map {
                AnimeSource(
                    id = it.id,
                    lang = it.lang,
                    name = it.name,
                    supportsLatest = it.supportsLatest,
                    isStub = false,
                )
            }
        val matches = animeId?.let { crossSourceFallback.getMatches(it) }.orEmpty().associateBy { it.sourceId }
        mutableState.update {
            State(
                isLoading = false,
                animeTitle = anime?.title,
                sources = sources,
                selectedIds = selected.filter { id -> sources.any { it.id == id } },
                usesDefault = animeId != null && ownIds == null,
                globalEnabled = playerPreferences.crossSourceFallback().get(),
                matches = matches,
            )
        }
    }

    fun toggle(sourceId: Long) {
        mutableState.update { state ->
            val selected = if (sourceId in state.selectedIds) {
                state.selectedIds - sourceId
            } else {
                // Kept in the order of the list
                state.sources.map { it.id }.filter { it in state.selectedIds || it == sourceId }
            }
            save(selected)
            state.copy(selectedIds = selected, usesDefault = false)
        }
    }

    fun move(fromIndex: Int, toIndex: Int) {
        mutableState.update { state ->
            if (fromIndex !in state.sources.indices || toIndex !in state.sources.indices) return@update state
            val sources = state.sources.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
            val selected = sources.map { it.id }.filter { it in state.selectedIds }
            if (selected != state.selectedIds) save(selected)
            state.copy(
                sources = sources,
                selectedIds = selected,
                usesDefault = state.usesDefault && selected == state.selectedIds,
            )
        }
    }

    fun useDefault() {
        if (animeId == null) return
        pendingSave.value = PendingSave(sourceIds = null)
    }

    fun forgetMatches() {
        val animeId = animeId ?: return
        viewModelScope.launchIO {
            crossSourceFallback.forgetMatches(animeId)
            mutableState.update { it.copy(matches = emptyMap()) }
        }
    }

    private fun save(selected: List<Long>) {
        if (animeId == null) {
            playerPreferences.crossSourceFallbackSources().set(selected)
        } else {
            pendingSave.value = PendingSave(selected)
        }
    }

    data class State(
        val isLoading: Boolean = true,
        val animeTitle: String? = null,
        val sources: List<AnimeSource> = emptyList(),
        val selectedIds: List<Long> = emptyList(),
        /** Whether the anime has no list of its own and uses the default one. */
        val usesDefault: Boolean = false,
        val globalEnabled: Boolean = false,
        val matches: Map<Long, AnimeFallbackMatch> = emptyMap(),
    )
}

@Composable
private fun ReorderableCollectionItemScope.FallbackSourceItem(
    source: AnimeSource,
    isSelected: Boolean,
    match: AnimeFallbackMatch?,
    onSelect: () -> Unit,
) {
    ListItem(
        modifier = Modifier.clickable(onClick = onSelect),
        supportingContent = {
            val matchText = match?.let {
                if (it.url == null) {
                    stringResource(TLMR.strings.fallback_sources_not_on_source)
                } else {
                    stringResource(TLMR.strings.fallback_sources_matched, it.title)
                }
            }
            Text(
                text = listOfNotNull(LocaleHelper.getDisplayName(source.lang), matchText).joinToString(" • "),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.medium),
            ) {
                Checkbox(checked = isSelected, onCheckedChange = null)
                AnimeSourceIcon(source = source)
            }
        },
        trailingContent = {
            Icon(
                imageVector = Icons.Outlined.DragHandle,
                contentDescription = null,
                modifier = Modifier.draggableHandle(),
            )
        },
        colors = ListItemDefaults.colors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
        ),
        content = {
            Text(text = source.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
    )
}
