package eu.kanade.tachiyomi.ui.history.anime

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.domain.entries.anime.interactor.UpdateAnime
import eu.kanade.domain.history.HistoryContent
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.toHistoryEntry
import eu.kanade.domain.items.episode.interactor.SetSeenStatus
import eu.kanade.domain.track.anime.interactor.AddAnimeTracks
import eu.kanade.presentation.entries.anime.components.cast.CastEpisode
import eu.kanade.tachiyomi.ui.history.PendingHistoryRemoval
import eu.kanade.tachiyomi.ui.player.cache.VideoCacheProxy
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import logcat.LogPriority
import tachiyomi.core.common.preference.CheckboxState
import tachiyomi.core.common.preference.mapAsCheckboxState
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.category.anime.interactor.GetAnimeCategories
import tachiyomi.domain.category.anime.interactor.SetAnimeCategories
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.entries.anime.interactor.GetDuplicateLibraryAnime
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.history.anime.interactor.GetAnimeHistory
import tachiyomi.domain.history.anime.interactor.GetNextEpisodes
import tachiyomi.domain.history.anime.interactor.RemoveAnimeHistory
import tachiyomi.domain.items.episode.interactor.GetEpisode
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.source.anime.service.AnimeSourceManager
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class AnimeHistoryViewModel(
    private val context: Context,
    private val addTracks: AddAnimeTracks,
    private val getCategories: GetAnimeCategories,
    private val getDuplicateLibraryAnime: GetDuplicateLibraryAnime,
    private val getHistory: GetAnimeHistory,
    private val getAnime: GetAnime,
    private val getEpisode: GetEpisode,
    private val getNextEpisodes: GetNextEpisodes,
    private val libraryPreferences: LibraryPreferences,
    private val removeHistory: RemoveAnimeHistory,
    private val setAnimeCategories: SetAnimeCategories,
    private val setSeenStatus: SetSeenStatus,
    private val updateAnime: UpdateAnime,
    private val sourceManager: AnimeSourceManager,
) : ViewModel() {

    val snackbarHostState: SnackbarHostState = SnackbarHostState()

    private val _events: Channel<Event> = Channel(Channel.UNLIMITED)
    val events: Flow<Event> = _events.receiveAsFlow()

    private val searchQuery = MutableStateFlow<String?>(null)

    private val dialog = MutableStateFlow<Dialog?>(null)

    private val pendingRemoval = PendingHistoryRemoval()

    private val history = searchQuery
        .flatMapLatest { query ->
            getHistory.subscribeEntries(query ?: "")
                .distinctUntilChanged()
                .catch { error ->
                    logcat(LogPriority.ERROR, error)
                    _events.send(Event.InternalError)
                }
                .map { entries ->
                    entries.map { it.toHistoryEntry(sourceManager.getOrStub(it.coverData.sourceId).name) }
                }
                .flowOn(Dispatchers.IO)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), null)

    val state: StateFlow<State> = combine(
        searchQuery,
        history,
        pendingRemoval.hiddenIds,
        dialog,
    ) { searchQuery, history, hiddenIds, dialog ->
        State(searchQuery = searchQuery, list = history?.toContent(hiddenIds, searchQuery), dialog = dialog)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), State())

    fun search(query: String?) {
        updateSearchQuery(query)
    }

    fun updateSearchQuery(query: String?) {
        searchQuery.update { query }
    }

    private fun List<HistoryEntry>.toContent(hiddenIds: Set<Long>, searchQuery: String?): HistoryContent {
        val content = HistoryContent.from(filterNot { it.historyId in hiddenIds })
        // Searching narrows the list down, so a carousel of unrelated titles would only get in the way.
        return if (searchQuery.isNullOrBlank()) content else content.copy(continueEntries = emptyList())
    }

    suspend fun getNextEpisode(): Episode? {
        return withIOContext { getNextEpisodes.await(onlyUnseen = false).firstOrNull() }
    }

    fun getNextEpisodeForAnime(animeId: Long, episodeId: Long, toCast: Boolean = false) {
        viewModelScope.launchIO {
            val episode = getNextEpisodes.await(animeId, episodeId, onlyUnseen = false).firstOrNull()
            _events.send(if (toCast && episode != null) Event.CastEpisode(episode) else Event.OpenEpisode(episode))
        }
    }

    suspend fun getAnime(animeId: Long): Anime? = withIOContext { getAnime.await(animeId) }

    suspend fun getEpisode(episodeId: Long): Episode? = withIOContext { getEpisode.await(episodeId) }

    /** The episodes of [entries] with their anime, in the same order. */
    suspend fun castEpisodes(entries: List<HistoryEntry>): List<CastEpisode> = withIOContext {
        val animeById = entries.map { it.titleId }.distinct()
            .mapNotNull { getAnime.await(it) }
            .associateBy { it.id }
        entries.mapNotNull { entry ->
            val anime = animeById[entry.titleId] ?: return@mapNotNull null
            getEpisode.await(entry.itemId)?.let { CastEpisode(anime, it) }
        }
    }

    /** Marks the episodes as seen like the updates screen does, then drops their cached video. */
    fun markEpisodesSeen(animeId: Long, episodeIds: List<Long>) {
        viewModelScope.launchIO {
            val episodes = episodeIds.mapNotNull { getEpisode.await(it) }
            setSeenStatus.await(seen = true, episodes = episodes.toTypedArray())
            val sourceId = getAnime.await(animeId)?.source ?: return@launchIO
            VideoCacheProxy.clearFinishedEpisodes(context, sourceId, episodes.map { it.url })
        }
    }

    /** Hides the rows right away; [commitRemoval] or [restoreHistory] settles them once the snackbar closes. */
    fun removeFromHistory(historyIds: List<Long>) {
        if (historyIds.isEmpty()) return
        pendingRemoval.hide(historyIds)
        _events.trySend(Event.EntriesRemoved(historyIds))
    }

    fun removeTitleFromHistory(animeId: Long) {
        val historyIds = history.value.orEmpty().filter { it.titleId == animeId }.map { it.historyId }
        removeFromHistory(historyIds)
    }

    fun restoreHistory(historyIds: List<Long>) {
        pendingRemoval.release(historyIds)
    }

    fun commitRemoval(historyIds: List<Long>) {
        viewModelScope.launchIO {
            removeHistory.awaitEntries(historyIds)
            pendingRemoval.release(historyIds)
        }
    }

    fun removeAllHistory() {
        viewModelScope.launchIO {
            val result = removeHistory.awaitAll()
            if (!result) return@launchIO
            _events.send(Event.HistoryCleared)
        }
    }

    fun setDialog(dialog: Dialog?) {
        this.dialog.update { dialog }
    }

    /**
     * Get user categories.
     *
     * @return List of categories, not including the default category
     */
    suspend fun getCategories(): List<Category> {
        return getCategories.await().filterNot { it.isSystemCategory }
    }

    private fun moveAnimeToCategory(animeId: Long, categories: Category?) {
        val categoryIds = listOfNotNull(categories).map { it.id }
        moveAnimeToCategory(animeId, categoryIds)
    }

    private fun moveAnimeToCategory(animeId: Long, categoryIds: List<Long>) {
        viewModelScope.launchIO {
            setAnimeCategories.await(animeId, categoryIds)
        }
    }

    fun moveAnimeToCategoriesAndAddToLibrary(anime: Anime, categories: List<Long>) {
        moveAnimeToCategory(anime.id, categories)
        if (anime.favorite) return

        viewModelScope.launchIO {
            updateAnime.awaitUpdateFavorite(anime.id, true)
        }
    }

    private suspend fun getAnimeCategoryIds(anime: Anime): List<Long> {
        return getCategories.await(anime.id)
            .map { it.id }
    }

    fun addFavorite(animeId: Long) {
        viewModelScope.launchIO {
            val anime = getAnime.await(animeId) ?: return@launchIO

            val duplicate = getDuplicateLibraryAnime.await(anime).getOrNull(0)
            if (duplicate != null) {
                dialog.update { Dialog.DuplicateAnime(anime, duplicate) }
                return@launchIO
            }

            addFavorite(anime)
        }
    }

    fun addFavorite(anime: Anime) {
        viewModelScope.launchIO {
            // Move to default category if applicable
            val categories = getCategories()
            val defaultCategoryId = libraryPreferences.defaultAnimeCategory.get().toLong()
            val defaultCategory = categories.find { it.id == defaultCategoryId }

            when {
                // Default category set
                defaultCategory != null -> {
                    val result = updateAnime.awaitUpdateFavorite(anime.id, true)
                    if (!result) return@launchIO
                    moveAnimeToCategory(anime.id, defaultCategory)
                }

                // Automatic 'Default' or no categories
                defaultCategoryId == 0L || categories.isEmpty() -> {
                    val result = updateAnime.awaitUpdateFavorite(anime.id, true)
                    if (!result) return@launchIO
                    moveAnimeToCategory(anime.id, null)
                }

                // Choose a category
                else -> showChangeCategoryDialog(anime)
            }

            // Sync with tracking services if applicable
            addTracks.bindEnhancedTrackers(anime, sourceManager.getOrStub(anime.source))
        }
    }

    fun showMigrateDialog(currentAnime: Anime, duplicate: Anime) {
        dialog.update { Dialog.Migrate(newAnime = currentAnime, oldAnime = duplicate) }
    }

    fun showChangeCategoryDialog(anime: Anime) {
        viewModelScope.launch {
            val categories = getCategories()
            val selection = getAnimeCategoryIds(anime)
            dialog.update {
                Dialog.ChangeCategory(
                    anime = anime,
                    initialSelection = categories.mapAsCheckboxState { it.id in selection }.toImmutableList(),
                )
            }
        }
    }

    @Immutable
    data class State(
        val searchQuery: String? = null,
        val list: HistoryContent? = null,
        val dialog: Dialog? = null,
    )

    sealed interface Dialog {
        data object DeleteAll : Dialog
        data class DuplicateAnime(val anime: Anime, val duplicate: Anime) : Dialog
        data class ChangeCategory(
            val anime: Anime,
            val initialSelection: ImmutableList<CheckboxState<Category>>,
        ) : Dialog
        data class Migrate(val newAnime: Anime, val oldAnime: Anime) : Dialog
    }

    sealed interface Event {
        data class EntriesRemoved(val historyIds: List<Long>) : Event
        data class OpenEpisode(val episode: Episode?) : Event
        data class CastEpisode(val episode: Episode) : Event
        data object InternalError : Event
        data object HistoryCleared : Event
    }
}
