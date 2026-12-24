package eu.kanade.tachiyomi.ui.browse.anime.source.feed

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import eu.kanade.core.preference.asState
import eu.kanade.domain.entries.anime.model.toDomainAnime
import eu.kanade.domain.source.anime.interactor.GetExhSavedSearch
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.browse.anime.SourceFeedUI
import eu.kanade.tachiyomi.animesource.AnimeCatalogueSource
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.model.AnimeHomeSection
import eu.kanade.tachiyomi.ui.browse.anime.source.homeSectionsOrEmpty
import eu.kanade.tachiyomi.ui.browse.feed.MAX_FEED_ITEMS
import exh.util.nullIfBlank
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.launchNonCancellable
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.lang.withUIContext
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.interactor.NetworkToLocalAnime
import tachiyomi.domain.entries.anime.model.withSourceCover
import tachiyomi.domain.source.anime.interactor.CountFeedSavedSearchBySourceId
import tachiyomi.domain.source.anime.interactor.DeleteFeedSavedSearchById
import tachiyomi.domain.source.anime.interactor.GetFeedSavedSearchBySourceId
import tachiyomi.domain.source.anime.interactor.GetSavedSearchBySourceIdFeed
import tachiyomi.domain.source.anime.interactor.InsertFeedSavedSearch
import tachiyomi.domain.source.anime.interactor.ReorderFeed
import tachiyomi.domain.source.anime.model.EXHSavedSearch
import tachiyomi.domain.source.anime.model.FeedSavedSearch
import tachiyomi.domain.source.anime.model.FeedSavedSearchUpdate
import tachiyomi.domain.source.anime.model.SavedSearch
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import tachiyomi.i18n.tail.TLMR
import xyz.nulldev.ts.api.http.serializer.FilterSerializer
import java.util.concurrent.Executors
import tachiyomi.domain.entries.anime.model.Anime as DomainAnime

@AssistedInject
open class SourceFeedScreenModel(
    @Assisted val sourceId: Long,
    uiPreferences: UiPreferences,
    private val sourceManager: AnimeSourceManager,
    private val getAnime: GetAnime,
    val networkToLocalAnime: NetworkToLocalAnime,
    private val getFeedSavedSearchBySourceId: GetFeedSavedSearchBySourceId,
    private val getSavedSearchBySourceIdFeed: GetSavedSearchBySourceIdFeed,
    private val countFeedSavedSearchBySourceId: CountFeedSavedSearchBySourceId,
    private val insertFeedSavedSearch: InsertFeedSavedSearch,
    private val deleteFeedSavedSearchById: DeleteFeedSavedSearchById,
    private val getExhSavedSearch: GetExhSavedSearch,
    // KMK -->
    private val reorderFeed: ReorderFeed,
    // KMK <--
) : ViewModel() {

    private val mutableState = MutableStateFlow(SourceFeedState())
    val state: StateFlow<SourceFeedState> = mutableState.asStateFlow()

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(sourceId: Long): SourceFeedScreenModel
    }

    var source = sourceManager.getOrStub(sourceId)

    private val coroutineDispatcher = Executors.newFixedThreadPool(5).asCoroutineDispatcher()

    private var homeSections: List<AnimeHomeSection>? = null

    private var feedJob: Job? = null

    val startExpanded by uiPreferences.expandFilters.asState(viewModelScope)

    init {
        // KMK -->
        viewModelScope.launch {
            var retry = 10
            while (source !is AnimeCatalogueSource && retry-- > 0) {
                // Sometime source is late to load, so we need to wait a bit
                delay(100)
                source = sourceManager.getOrStub(sourceId)
            }
            val source = source
            if (source !is AnimeCatalogueSource) return@launch
            // KMK <--

            setFilters(source.getFilterList())
            // KMK -->
            reloadSavedSearches()
            // KMK <--
            getFeedSavedSearchBySourceId.subscribe(source.id)
                .onEach {
                    val items = getSourcesToGetFeed(it)
                    mutableState.update { state ->
                        state.copy(
                            items = items,
                        )
                    }
                    getFeed(items)
                }
                .launchIn(viewModelScope)
        }
    }

    // KMK-->
    fun resetFilters() {
        val source = source
        if (source !is AnimeCatalogueSource) return

        setFilters(source.getFilterList())

        reloadSavedSearches()
    }
    // KMK <--

    fun setFilters(filters: AnimeFilterList) {
        mutableState.update { it.copy(filters = filters) }
    }

    private suspend fun hasTooManyFeeds(): Boolean {
        return countFeedSavedSearchBySourceId.await(source.id) > MAX_FEED_ITEMS
    }

    fun createFeed(savedSearchId: Long) {
        viewModelScope.launchNonCancellable {
            insertFeedSavedSearch.await(
                FeedSavedSearch(
                    id = -1,
                    source = source.id,
                    savedSearch = savedSearchId,
                    global = false,
                    feedOrder = 0,
                ),
            )
        }
    }

    fun deleteFeed(feed: FeedSavedSearch) {
        viewModelScope.launchNonCancellable {
            deleteFeedSavedSearchById.await(feed.id)
        }
    }

    // KMK -->
    fun moveUp(feed: FeedSavedSearch) {
        viewModelScope.launch {
            reorderFeed.moveUp(feed, false)
        }
    }

    fun moveDown(feed: FeedSavedSearch) {
        viewModelScope.launch {
            reorderFeed.moveDown(feed, false)
        }
    }

    fun sortAlphabetically() {
        viewModelScope.launchNonCancellable {
            reorderFeed.sortAlphabetically(
                state.value.items
                    .filterIsInstance<SourceFeedUI.SourceSavedSearch>()
                    .sortedBy { feed -> feed.title }
                    .mapIndexed { index, feed ->
                        FeedSavedSearchUpdate(
                            id = feed.feed.id,
                            feedOrder = index.toLong(),
                        )
                    },
            )
        }
    }
    // KMK <--

    private suspend fun getSourcesToGetFeed(feedSavedSearch: List<FeedSavedSearch>): ImmutableList<SourceFeedUI> {
        // KMK -->
        val source = source
        // KMK <--
        if (source !is AnimeCatalogueSource) return persistentListOf()
        val savedSearches = getSavedSearchBySourceIdFeed.await(source.id)
            .associateBy { it.id }

        return (
            listOfNotNull(
                if (source.supportsLatest) {
                    SourceFeedUI.Latest(null)
                } else {
                    null
                },
                SourceFeedUI.Browse(null),
            ) + homeSections(source)
                .mapIndexed { index, section ->
                    SourceFeedUI.SourceSection(index, section.name, section.filters, null)
                } +
                feedSavedSearch
                    .map { SourceFeedUI.SourceSavedSearch(it, savedSearches[it.savedSearch]!!, null) }
            )
            .toImmutableList()
    }

    /**
     * The rows the source defines, asked once per screen model: it is extension code, so it runs off the main
     * thread and an extension built against an older API or a failing one just yields no rows.
     */
    private suspend fun homeSections(source: AnimeCatalogueSource): List<AnimeHomeSection> {
        homeSections?.let { return it }
        return source.homeSectionsOrEmpty().also { homeSections = it }
    }

    /** Requests every row again, keeping the current results until the new ones arrive or if they fail. */
    fun refresh() {
        if (source !is AnimeCatalogueSource) return
        mutableState.update { it.copy(isRefreshing = true) }
        getFeed(state.value.items)
    }

    /**
     * Initiates get manga per feed.
     */
    private fun getFeed(feedSavedSearch: List<SourceFeedUI>) {
        // KMK -->
        val source = source
        // KMK <--
        if (source !is AnimeCatalogueSource) return
        feedJob?.cancel()
        feedJob = viewModelScope.launch {
            feedSavedSearch.map { sourceFeed ->
                async {
                    var error: Throwable? = null
                    val page = try {
                        withContext(coroutineDispatcher) {
                            when (sourceFeed) {
                                is SourceFeedUI.Browse -> source.getPopularAnime(1)

                                is SourceFeedUI.Latest -> source.getLatestUpdates(1)

                                is SourceFeedUI.SourceSection -> source.getSearchAnime(1, "", sourceFeed.filters)

                                is SourceFeedUI.SourceSavedSearch -> source.getSearchAnime(
                                    page = 1,
                                    query = sourceFeed.savedSearch.query.orEmpty(),
                                    filters = getFilterList(sourceFeed.savedSearch, source),
                                )
                            }
                        }.animes
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        error = e
                        emptyList()
                    }

                    val titles = withIOContext {
                        page.map {
                            // KMK -->
                            it.toDomainAnime(source.id)
                            // KMK <--
                        }
                    }

                    val rowError = error
                    if (rowError != null && !sourceFeed.results.isNullOrEmpty()) return@async

                    mutableState.update { state ->
                        state.copy(
                            items = state.items.map { item ->
                                if (item.id == sourceFeed.id) sourceFeed.withResults(titles) else item
                            }.toImmutableList(),
                            errors = if (rowError != null) {
                                state.errors + (sourceFeed.id to rowError)
                            } else {
                                state.errors - sourceFeed.id
                            },
                        )
                    }
                }
            }.awaitAll()
            mutableState.update { it.copy(isRefreshing = false) }
        }
    }

    private val filterSerializer = FilterSerializer()

    fun serializeFilters(filters: AnimeFilterList): String = Json.encodeToString(filterSerializer.serialize(filters))

    private fun getFilterList(savedSearch: SavedSearch, source: AnimeCatalogueSource): AnimeFilterList {
        val filters = savedSearch.filtersJson ?: return AnimeFilterList()
        return runCatching {
            val originalFilters = source.getFilterList()
            filterSerializer.deserialize(
                filters = originalFilters,
                json = Json.decodeFromString(filters),
            )
            originalFilters
        }.getOrElse { AnimeFilterList() }
    }

    @Composable
    fun getManga(initialManga: DomainAnime): State<DomainAnime> {
        return produceState(initialValue = initialManga) {
            getAnime.subscribe(initialManga.url, initialManga.source)
                .collectLatest { manga ->
                    value = manga
                        ?.withSourceCover(initialManga)
                        // KMK -->
                        ?: initialManga
                    // KMK <--
                }
        }
    }

    // KMK -->
    private fun reloadSavedSearches() {
        viewModelScope.launchIO {
            val searches = loadSearches()
            mutableState.update { it.copy(savedSearches = searches) }
        }
    }
    // KMK <--

    private suspend fun loadSearches() =
        getExhSavedSearch.await(source.id, (source as AnimeCatalogueSource)::getFilterList)
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER, EXHSavedSearch::name))
            .toImmutableList()

    fun onFilter(onBrowseClick: (query: String?, filters: String?) -> Unit) {
        // KMK -->
        val source = source
        // KMK <--
        if (source !is AnimeCatalogueSource) return
        viewModelScope.launchIO {
            val allDefault = state.value.filters == source.getFilterList()
            dismissDialog()
            if (allDefault) {
                onBrowseClick(
                    state.value.searchQuery?.nullIfBlank(),
                    null,
                )
            } else {
                onBrowseClick(
                    state.value.searchQuery?.nullIfBlank(),
                    serializeFilters(state.value.filters),
                )
            }
        }
    }

    /** Open a saved search */
    fun onSavedSearch(
        // KMK -->
        loadedSearch: EXHSavedSearch,
        // KMK <--
        onBrowseClick: (query: String?, searchId: Long) -> Unit,
        onToast: (StringResource) -> Unit,
    ) {
        // KMK -->
        val source = source
        // KMK <--
        if (source !is AnimeCatalogueSource) return
        viewModelScope.launchIO {
            // KMK -->
            val search = getExhSavedSearch.awaitOne(loadedSearch.id, source::getFilterList) ?: loadedSearch
            // KMK <--

            if (search.filterList == null && state.value.filters.isNotEmpty()) {
                withUIContext {
                    onToast(TLMR.strings.save_search_invalid)
                }
                return@launchIO
            }

            val allDefault = search.filterList != null && search.filterList == source.getFilterList()
            dismissDialog()

            if (!allDefault) {
                onBrowseClick(
                    state.value.searchQuery?.nullIfBlank(),
                    search.id,
                )
            }
        }
    }

    fun onSavedSearchAddToFeed(
        search: EXHSavedSearch,
        onToast: (StringResource) -> Unit,
    ) {
        viewModelScope.launchIO {
            if (hasTooManyFeeds()) {
                withUIContext {
                    onToast(TLMR.strings.too_many_in_feed)
                }
                return@launchIO
            }
            openAddFeed(search.id, search.name)
        }
    }

    fun search(query: String?) {
        mutableState.update { it.copy(searchQuery = query) }
    }

    fun openFilterSheet() {
        mutableState.update { it.copy(dialog = Dialog.Filter) }
    }

    fun openDeleteFeed(feed: FeedSavedSearch) {
        mutableState.update { it.copy(dialog = Dialog.DeleteFeed(feed)) }
    }

    // KMK -->
    fun openActionsDialog(
        feed: SourceFeedUI.SourceSavedSearch,
        canMoveUp: Boolean,
        canMoveDown: Boolean,
    ) {
        viewModelScope.launchIO {
            mutableState.update { state ->
                state.copy(
                    dialog = Dialog.FeedActions(
                        feedItem = feed,
                        canMoveUp = canMoveUp,
                        canMoveDown = canMoveDown,
                    ),
                )
            }
        }
    }

    fun showDialog(dialog: Dialog) {
        if (!state.value.isLoading) {
            mutableState.update {
                it.copy(dialog = dialog)
            }
        }
    }
    // KMK <--

    private fun openAddFeed(feedId: Long, name: String) {
        mutableState.update { it.copy(dialog = Dialog.AddFeed(feedId, name)) }
    }

    fun dismissDialog() {
        mutableState.update { it.copy(dialog = null) }
    }

    sealed class Dialog {
        data object Filter : Dialog()
        data class DeleteFeed(val feed: FeedSavedSearch) : Dialog()
        data class AddFeed(val feedId: Long, val name: String) : Dialog()

        // KMK -->
        data class FeedActions(
            val feedItem: SourceFeedUI.SourceSavedSearch,
            val canMoveUp: Boolean,
            val canMoveDown: Boolean,
        ) : Dialog()

        data object SortAlphabetically : Dialog()
        // KMK <--
    }

    override fun onCleared() {
        super.onCleared()
        coroutineDispatcher.close()
    }
}

@Immutable
data class SourceFeedState(
    val searchQuery: String? = null,
    val items: ImmutableList<SourceFeedUI> = persistentListOf(),
    val filters: AnimeFilterList = AnimeFilterList(),
    val savedSearches: ImmutableList<EXHSavedSearch> = persistentListOf(),
    val dialog: SourceFeedScreenModel.Dialog? = null,
    val isRefreshing: Boolean = false,
    val errors: Map<Long, Throwable> = emptyMap(),
) {
    val isLoading
        get() = items.isEmpty()
}
