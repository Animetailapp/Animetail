package eu.kanade.presentation.more.settings.screen.advanced

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastMap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.async.coroutines.awaitAsList
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.browse.anime.components.AnimeSourceIcon
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.tachiyomi.animesource.model.FetchType
import eu.kanade.tachiyomi.data.cache.AnimeBackgroundCache
import eu.kanade.tachiyomi.data.cache.AnimeCoverCache
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import mihon.app.di.appGraph
import mihon.core.navigation.LocalNavigator
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.launchUI
import tachiyomi.core.common.util.lang.toLong
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.lang.withNonCancellableContext
import tachiyomi.data.source.anime.mapSourceToDomainSource
import tachiyomi.domain.source.anime.interactor.GetAnimeSourcesWithNonLibraryAnime
import tachiyomi.domain.source.anime.model.AnimeSource
import tachiyomi.domain.source.anime.model.AnimeSourceWithIds
import tachiyomi.domain.source.anime.model.StubAnimeSource
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.mi.data.AnimeDatabase
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.presentation.core.util.selectedBackground

@Composable
fun ClearAnimeDatabaseScreen() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<ClearAnimeDatabaseViewModel>()
    val state by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    val confirmClear by remember { context.appGraph.libraryPreferences.confirmDatabaseClear }.collectAsState()

    fun clearSelected(keepWatchedAnime: Boolean) {
        scope.launchUI {
            viewModel.removeAnimeBySourceId(keepWatchedAnime)
            viewModel.clearSelection()
            viewModel.hideConfirmation()
            context.toast(MR.strings.clear_database_completed)
        }
    }

    when (val s = state) {
        is ClearAnimeDatabaseViewModel.State.Loading -> LoadingScreen()

        is ClearAnimeDatabaseViewModel.State.Ready -> {
            if (s.showConfirmation) {
                var keepWatchedAnime by remember { mutableStateOf(true) }
                AlertDialog(
                    title = {
                        Text(text = stringResource(MR.strings.are_you_sure))
                    },
                    onDismissRequest = viewModel::hideConfirmation,
                    confirmButton = {
                        TextButton(
                            onClick = { clearSelected(keepWatchedAnime) },
                        ) {
                            Text(text = stringResource(MR.strings.action_ok))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = viewModel::hideConfirmation) {
                            Text(text = stringResource(MR.strings.action_cancel))
                        }
                    },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(text = stringResource(MR.strings.clear_database_text))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(MR.strings.clear_db_exclude_read),
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(
                                    checked = keepWatchedAnime,
                                    onCheckedChange = { keepWatchedAnime = it },
                                )
                            }
                            if (!keepWatchedAnime) {
                                Text(
                                    text = stringResource(MR.strings.clear_database_history_warning),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    },
                )
            }

            Scaffold(
                topBar = { scrollBehavior ->
                    AppBar(
                        title = stringResource(AYMR.strings.pref_clear_anime_database),
                        navigateUp = navigator::pop,
                        actions = {
                            if (s.items.isNotEmpty()) {
                                AppBarActions(
                                    actions = persistentListOf(
                                        AppBar.Action(
                                            title = stringResource(MR.strings.action_select_all),
                                            icon = Icons.Outlined.SelectAll,
                                            onClick = viewModel::selectAll,
                                        ),
                                        AppBar.Action(
                                            title = stringResource(MR.strings.action_select_all),
                                            icon = Icons.Outlined.FlipToBack,
                                            onClick = viewModel::invertSelection,
                                        ),
                                    ),
                                )
                            }
                        },
                        scrollBehavior = scrollBehavior,
                    )
                },
            ) { contentPadding ->
                if (s.items.isEmpty()) {
                    EmptyScreen(
                        message = stringResource(MR.strings.database_clean),
                        modifier = Modifier.padding(contentPadding),
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .padding(contentPadding)
                            .fillMaxSize(),
                    ) {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                        ) {
                            items(s.items) { sourceWithCount ->
                                ClearDatabaseItem(
                                    source = sourceWithCount.source,
                                    count = sourceWithCount.count,
                                    isSelected = s.selection.contains(sourceWithCount.id),
                                    onClickSelect = {
                                        viewModel.toggleSelection(
                                            sourceWithCount.source,
                                        )
                                    },
                                )
                            }
                        }

                        HorizontalDivider()

                        Button(
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .fillMaxWidth(),
                            onClick = {
                                if (confirmClear) {
                                    viewModel.showConfirmation()
                                } else {
                                    clearSelected(
                                        keepWatchedAnime = true,
                                    )
                                }
                            },
                            enabled = s.selection.isNotEmpty(),
                        ) {
                            Text(
                                text = stringResource(MR.strings.action_delete),
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClearDatabaseItem(
    source: AnimeSource,
    count: Long,
    isSelected: Boolean,
    onClickSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .selectedBackground(isSelected)
            .clickable(onClick = onClickSelect)
            .padding(horizontal = 8.dp)
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimeSourceIcon(source = source)
        Column(
            modifier = Modifier
                .padding(start = 8.dp)
                .weight(1f),
        ) {
            Text(
                text = source.visualName,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(text = stringResource(MR.strings.clear_database_source_item_count, count))
        }
        Checkbox(
            checked = isSelected,
            onCheckedChange = { onClickSelect() },
        )
    }
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class ClearAnimeDatabaseViewModel(
    private val database: AnimeDatabase,
    private val coverCache: AnimeCoverCache,
    private val backgroundCache: AnimeBackgroundCache,
    private val getSourcesWithNonLibraryAnime: GetAnimeSourcesWithNonLibraryAnime,
    private val sourceManager: AnimeSourceManager,
) : ViewModel() {

    val state: StateFlow<ClearAnimeDatabaseViewModel.State>
        field = MutableStateFlow<ClearAnimeDatabaseViewModel.State>(State.Loading)

    init {
        viewModelScope.launchIO {
            getSourcesWithNonLibraryAnime.subscribe()
                .collectLatest { list ->
                    val items = list.groupBy { it.sourceId }
                        .map { (sourceId, deletableAnime) ->
                            val source = sourceManager.getOrStub(sourceId)
                            val domainSource = mapSourceToDomainSource(source).copy(
                                isStub = source is StubAnimeSource,
                            )

                            val ids = mutableListOf<Long>()
                            val orphaned = mutableListOf<Long>()

                            deletableAnime.forEach {
                                ids.add(it.animeId)
                                if (it.fetchType == FetchType.Seasons) {
                                    val (childrenIds, orphanedIds) = getDeletableChildren(it.animeId)
                                    ids.addAll(childrenIds)
                                    orphaned.addAll(orphanedIds)
                                }
                            }

                            AnimeSourceWithIds(domainSource, ids, orphaned)
                        }

                    state.update { old ->
                        val items = items.sortedBy { it.name }
                        when (old) {
                            State.Loading -> State.Ready(items)
                            is State.Ready -> old.copy(items = items)
                        }
                    }
                }
        }
    }

    /**
     * Get all children of an anime that can be deleted, as well as any orphans.
     * Children that are favorited needs their parentId removed or else they won't be
     * able to be removed later.
     */
    private suspend fun getDeletableChildren(animeId: Long): Pair<List<Long>, List<Long>> {
        val ids = mutableListOf<Long>()
        val orphaned = mutableListOf<Long>()
        val children = getSourcesWithNonLibraryAnime.getDeletableChildren(animeId)
        children.forEach { c ->
            if (c.favorite) {
                orphaned.add(c.id)
            } else {
                ids.add(c.id)
                if (c.fetchType == FetchType.Seasons) {
                    val (childrenIds, orphanedIds) = getDeletableChildren(c.id)
                    ids.addAll(childrenIds)
                    orphaned.addAll(orphanedIds)
                }
            }
        }
        return Pair(ids, orphaned)
    }

    suspend fun removeAnimeBySourceId(keepWatchedAnime: Boolean) = withNonCancellableContext {
        val state = state.value as? State.Ready ?: return@withNonCancellableContext
        val selected = state.items.filter { it.id in state.selection }

        val animeIds = selected.flatMap { it.ids }
        val orphaned = selected.flatMap { it.orphaned }
            .filterNot { it in animeIds }

        database.animesQueries.deleteNonLibraryAnime(animeIds, keepWatchedAnime.toLong())
        database.animesQueries.removeParentIdByIds(orphaned)
        database.animehistoryQueries.removeResettedHistory()

        withIOContext {
            val remainingAnimeIds: suspend () -> List<Long> = { database.animesQueries.getAllAnimeIds().awaitAsList() }
            coverCache.deleteOrphanedCustomCovers(remainingAnimeIds)
            backgroundCache.deleteOrphanedCustomBackgrounds(remainingAnimeIds)
        }
    }

    fun toggleSelection(source: AnimeSource) = state.update { state ->
        if (state !is State.Ready) return@update state
        val mutableList = state.selection.toMutableList()
        if (mutableList.contains(source.id)) {
            mutableList.remove(source.id)
        } else {
            mutableList.add(source.id)
        }
        state.copy(selection = mutableList)
    }

    fun clearSelection() = state.update { state ->
        if (state !is State.Ready) return@update state
        state.copy(selection = emptyList())
    }

    fun selectAll() = state.update { state ->
        if (state !is State.Ready) return@update state
        state.copy(selection = state.items.fastMap { it.id })
    }

    fun invertSelection() = state.update { state ->
        if (state !is State.Ready) return@update state
        state.copy(
            selection = state.items
                .fastMap { it.id }
                .filterNot { it in state.selection },
        )
    }

    fun showConfirmation() = state.update { state ->
        if (state !is State.Ready) return@update state
        state.copy(showConfirmation = true)
    }

    fun hideConfirmation() = state.update { state ->
        if (state !is State.Ready) return@update state
        state.copy(showConfirmation = false)
    }

    sealed interface State {
        @Immutable
        data object Loading : State

        @Immutable
        data class Ready(
            val items: List<AnimeSourceWithIds>,
            val selection: List<Long> = emptyList(),
            val showConfirmation: Boolean = false,
        ) : State
    }
}
