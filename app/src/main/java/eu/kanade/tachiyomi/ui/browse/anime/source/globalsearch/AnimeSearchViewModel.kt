package eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.produceState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import eu.kanade.domain.entries.anime.model.toDomainAnime
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.extension.anime.AnimeExtensionManager
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.mutate
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tachiyomi.core.common.preference.toggle
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.interactor.NetworkToLocalAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.source.anime.service.AnimeSourceManager

abstract class AnimeSearchViewModel(
    initialState: State = State(),
    sourcePreferences: SourcePreferences,
    private val sourceManager: AnimeSourceManager,
    private val extensionManager: AnimeExtensionManager,
    private val networkToLocalAnime: NetworkToLocalAnime,
    private val getAnime: GetAnime,
    private val preferences: SourcePreferences,
) : ViewModel() {

    val state: StateFlow<State>
        field = MutableStateFlow<State>(initialState)

    // Subclasses can't touch the backing field (Kotlin forbids a visibility modifier on one),
    // so state writes from them go through here.
    protected fun updateState(function: (State) -> State) {
        state.update(function)
    }

    private val coroutineDispatcher = Dispatchers.IO.limitedParallelism(5)
    private var searchJob: Job? = null

    private val enabledLanguages = sourcePreferences.enabledLanguages.get()
    private val disabledSources = sourcePreferences.disabledAnimeSources.get()
    protected val pinnedSources = sourcePreferences.pinnedAnimeSources.get()

    private var lastQuery: String? = null
    private var lastSourceFilter: AnimeSourceFilter? = null

    protected var extensionFilter: String? = null

    private val sortComparator = { map: Map<AnimeSource, AnimeSearchItemResult> ->
        compareBy<AnimeSource>(
            { (map[it] as? AnimeSearchItemResult.Success)?.isEmpty ?: true },
            { "${it.id}" !in pinnedSources },
            { "${it.name.lowercase()} (${it.lang})" },
        )
    }

    init {
        viewModelScope.launch {
            preferences.globalSearchFilterState.changes().collectLatest { onlyShowHasResults ->
                state.update { it.copy(onlyShowHasResults = onlyShowHasResults) }
            }
        }
    }

    @Composable
    fun getAnime(initialAnime: Anime): androidx.compose.runtime.State<Anime> {
        return produceState(initialValue = initialAnime) {
            getAnime.subscribe(initialAnime.url, initialAnime.source)
                .filterNotNull()
                .collectLatest { anime ->
                    value = anime
                }
        }
    }

    open fun getEnabledSources(): List<AnimeSource> {
        return sourceManager.getAll()
            .filter { it.lang in enabledLanguages && "${it.id}" !in disabledSources }
            .sortedWith(
                compareBy(
                    { "${it.id}" !in pinnedSources },
                    { "${it.name.lowercase()} (${it.lang})" },
                ),
            )
    }

    private suspend fun getSelectedSources(): List<AnimeSource> {
        val enabledSources = getEnabledSources()

        val filter = extensionFilter
        if (filter.isNullOrEmpty()) {
            return enabledSources
        }

        return extensionManager.getLoadedExtensions()
            .filter { it.pkgName == filter }
            .flatMap { it.sources }
            .filter { it in enabledSources }
    }

    fun updateSearchQuery(query: String?) {
        state.update { it.copy(searchQuery = query) }
    }

    fun setSourceFilter(filter: AnimeSourceFilter) {
        state.update { it.copy(sourceFilter = filter) }
        search()
    }

    fun toggleFilterResults() {
        preferences.globalSearchFilterState.toggle()
    }

    fun search() {
        val query = state.value.searchQuery
        val sourceFilter = state.value.sourceFilter

        if (query.isNullOrBlank()) return
        val sameQuery = this.lastQuery == query
        if (sameQuery && this.lastSourceFilter == sourceFilter) return

        this.lastQuery = query
        this.lastSourceFilter = sourceFilter

        startSearch(query, reuseResults = sameQuery, refresh = false)
    }

    /** Repeats the last search in every source, keeping the current results until the new ones arrive or if they fail. */
    fun refresh() {
        val query = lastQuery ?: return
        startSearch(query, reuseResults = true, refresh = true)
    }

    private fun startSearch(query: String, reuseResults: Boolean, refresh: Boolean) {
        searchJob?.cancel()
        state.update { it.copy(isRefreshing = refresh) }

        searchJob = viewModelScope.launch {
            val sources = getSelectedSources()

            // Reuse previous results if possible
            if (reuseResults) {
                val existingResults = state.value.items.filterValues {
                    !refresh || (it is AnimeSearchItemResult.Success && !it.isEmpty)
                }
                updateItems(
                    sources
                        .associateWith { existingResults[it] ?: AnimeSearchItemResult.Loading }
                        .toPersistentMap(),
                )
            } else {
                updateItems(
                    sources
                        .associateWith { AnimeSearchItemResult.Loading }
                        .toPersistentMap(),
                )
            }
            sources.map { source ->
                async {
                    if (!refresh && state.value.items[source] !is AnimeSearchItemResult.Loading) {
                        return@async
                    }
                    try {
                        val filterList = try {
                            source.getFilterList()
                        } catch (_: LinkageError) {
                            AnimeFilterList()
                        } catch (_: AbstractMethodError) {
                            AnimeFilterList()
                        }
                        val page = withContext(coroutineDispatcher) {
                            source.getSearchAnime(1, query, filterList)
                        }

                        val titles = page.animes.map {
                            networkToLocalAnime.await(it.toDomainAnime(source.id))
                        }

                        if (isActive) {
                            updateItem(source, AnimeSearchItemResult.Success(titles))
                        }
                    } catch (e: Throwable) {
                        if (e is CancellationException) throw e
                        if (isActive && state.value.items[source] is AnimeSearchItemResult.Loading) {
                            updateItem(source, AnimeSearchItemResult.Error(e))
                        }
                    }
                }
            }
                .awaitAll()
            state.update { it.copy(isRefreshing = false) }
        }
    }

    private fun updateItems(items: PersistentMap<AnimeSource, AnimeSearchItemResult>) {
        state.update {
            it.copy(
                items = items
                    .toSortedMap(sortComparator(items))
                    .toPersistentMap(),
            )
        }
    }

    private fun updateItem(source: AnimeSource, result: AnimeSearchItemResult) {
        state.update { currentState ->
            val newItems = currentState.items.mutate {
                it[source] = result
            }
            currentState.copy(
                items = newItems.toSortedMap(sortComparator(newItems)).toPersistentMap(),
            )
        }
    }

    @Immutable
    data class State(
        val fromSourceId: Long? = null,
        val searchQuery: String? = null,
        val sourceFilter: AnimeSourceFilter = AnimeSourceFilter.PinnedOnly,
        val onlyShowHasResults: Boolean = false,
        val isRefreshing: Boolean = false,
        val items: PersistentMap<AnimeSource, AnimeSearchItemResult> = persistentMapOf(),
    ) {
        val progress: Int = items.count { it.value !is AnimeSearchItemResult.Loading }
        val total: Int = items.size
        val filteredItems = items.filter { (_, result) -> result.isVisible(onlyShowHasResults) }
    }
}

enum class AnimeSourceFilter {
    All,
    PinnedOnly,
}

sealed interface AnimeSearchItemResult {
    data object Loading : AnimeSearchItemResult

    data class Error(
        val throwable: Throwable,
    ) : AnimeSearchItemResult

    data class Success(
        val result: List<Anime>,
    ) : AnimeSearchItemResult {
        val isEmpty: Boolean
            get() = result.isEmpty()
    }

    fun isVisible(onlyShowHasResults: Boolean): Boolean {
        return !onlyShowHasResults || (this is Success && !this.isEmpty)
    }
}
