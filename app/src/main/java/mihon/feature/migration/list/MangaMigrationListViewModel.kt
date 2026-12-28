package mihon.feature.migration.list

import androidx.annotation.FloatRange
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import eu.kanade.domain.entries.manga.interactor.UpdateManga
import eu.kanade.domain.entries.manga.model.toSManga
import eu.kanade.domain.items.chapter.interactor.SyncChaptersWithSource
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.MangaSource
import eu.kanade.tachiyomi.source.manga.getNameForMangaInfo
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import logcat.LogPriority
import mihon.domain.migration.usecases.MigrateMangaUseCase
import mihon.domain.upcoming.manga.NamedChapter
import mihon.domain.upcoming.manga.latestChapterNumber
import mihon.feature.migration.list.models.MigratingManga
import mihon.feature.migration.list.models.MigratingManga.SearchResult
import mihon.feature.migration.list.search.SmartSourceSearchEngine
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.manga.interactor.GetManga
import tachiyomi.domain.entries.manga.interactor.NetworkToLocalManga
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.items.chapter.interactor.GetChaptersByMangaId
import tachiyomi.domain.source.manga.service.MangaSourceManager

@AssistedInject
class MangaMigrationListViewModel(
    @Assisted mangaIds: Collection<Long>,
    @Assisted extraSearchQuery: String?,
    private val preferences: SourcePreferences,
    private val sourceManager: MangaSourceManager,
    private val getManga: GetManga,
    private val networkToLocalManga: NetworkToLocalManga,
    private val updateManga: UpdateManga,
    private val syncChaptersWithSource: SyncChaptersWithSource,
    private val getChaptersByMangaId: GetChaptersByMangaId,
    private val migrateManga: MigrateMangaUseCase,
) : ViewModel() {

    val state: StateFlow<MangaMigrationListViewModel.State>
        field = MutableStateFlow<MangaMigrationListViewModel.State>(State())

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(mangaIds: Collection<Long>, extraSearchQuery: String?): MangaMigrationListViewModel
    }

    private val smartSearchEngine = SmartSourceSearchEngine(extraSearchQuery)

    val items
        inline get() = state.value.items

    private val hideUnmatched = false // preferences.migrationHideUnmatched.get()
    private val hideWithoutUpdates = false // preferences.migrationHideWithoutUpdates.get()

    private val navigateBackChannel = Channel<Unit>()
    val navigateBackEvent = navigateBackChannel.receiveAsFlow()

    private var migrateJob: Job? = null

    init {
        viewModelScope.launchIO {
            val manga = mangaIds
                .map {
                    async {
                        val manga = getManga.await(it) ?: return@async null
                        val chapterInfo = getChapterInfo(manga)
                        MigratingManga(
                            manga = manga,
                            chapterCount = chapterInfo.chapterCount,
                            latestChapter = chapterInfo.latestChapter,
                            source = sourceManager.getOrStub(manga.source).getNameForMangaInfo(preferences),
                            parentContext = viewModelScope.coroutineContext,
                        )
                    }
                }
                .awaitAll()
                .filterNotNull()
            state.update { it.copy(items = manga.toPersistentList()) }
            runMigrations(manga)
        }
    }

    private suspend fun getChapterInfo(manga: Manga) = getChaptersByMangaId.await(manga.id).let { chapters ->
        ChapterInfo(
            latestChapter = latestChapterNumber(
                mangaTitle = manga.title,
                chapters = chapters.map { NamedChapter(it.name, it.chapterNumber, it.dateUpload) },
            ),
            chapterCount = chapters.size,
        )
    }

    private suspend fun runMigrations(items: List<MigratingManga>) {
        val semaphore = Semaphore(3)
        val deepSearchMode = false // preferences.migrationDeepSearchMode.get()
        val prioritizeByChapters = false // preferences.migrationPrioritizeByChapters.get()
        val sourceIds = preferences.migrationMangaSources.get()

        items.forEach { manga ->
            manga.migrationScope.launch {
                semaphore.withPermit {
                    val result = searchManga(manga.manga, sourceIds, deepSearchMode, prioritizeByChapters)
                    manga.searchResult.value = result?.first?.toSuccessSearchResult() ?: SearchResult.NotFound

                    if (result != null && result.first.thumbnailUrl == null) {
                        try {
                            val newManga = sourceManager.getOrStub(
                                result.first.source,
                            ).getMangaUpdate(
                                manga = result.first.toSManga(),
                                chapters = emptyList(),
                                fetchDetails = true,
                                fetchChapters = false,
                            ).manga
                            updateManga.awaitUpdateFromSource(result.first, newManga, true)
                        } catch (e: Throwable) {
                            if (e is CancellationException) throw e
                            logcat(LogPriority.WARN, e)
                        }
                    }

                    if (result == null && hideUnmatched) {
                        removeManga(manga.manga.id)
                    }
                    updateMigrationProgress()
                }
            }
        }
    }

    private suspend fun searchManga(
        manga: Manga,
        sourceIds: List<Long>,
        deepSearchMode: Boolean,
        prioritizeByChapters: Boolean,
    ): Pair<Manga, ChapterInfo>? {
        val sources = sourceIds
            .mapNotNull { sourceManager.get(it) as? CatalogueSource }

        return if (prioritizeByChapters) {
            val results = sources.map { source ->
                viewModelScope.async { searchSource(manga, source, deepSearchMode) }
            }
                .awaitAll()
                .filterNotNull()

            results.maxByOrNull { it.second.latestChapter ?: 0.0 }
        } else {
            for (source in sources) {
                val result = searchSource(manga, source, deepSearchMode)
                if (result != null) return result
            }
            null
        }
    }

    private suspend fun searchSource(
        manga: Manga,
        source: CatalogueSource,
        deepSearchMode: Boolean,
    ): Pair<Manga, ChapterInfo>? {
        return try {
            val searchResult = if (deepSearchMode) {
                smartSearchEngine.deepSearch(source, manga.title)
            } else {
                smartSearchEngine.regularSearch(source, manga.title)
            }

            if (searchResult == null || (searchResult.url == manga.url && source.id == manga.source)) return null

            val localManga = networkToLocalManga.await(searchResult)
            fetchChapters(localManga, source)
            localManga to getChapterInfo(localManga)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    /** Saves the chapters the source lists for [manga], so the list can tell how far it goes. */
    private suspend fun fetchChapters(manga: Manga, source: MangaSource) {
        try {
            val chapters = source.getMangaUpdate(
                manga = manga.toSManga(),
                chapters = emptyList(),
                fetchDetails = false,
                fetchChapters = true,
            ).chapters
            syncChaptersWithSource.await(chapters, manga, source)
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            logcat(LogPriority.ERROR, e)
        }
    }

    private fun updateMigrationProgress() {
        state.update { state ->
            state.copy(
                finishedCount = items.count { it.searchResult.value != SearchResult.Searching },
                migrationComplete = migrationComplete(),
            )
        }
    }

    private fun migrationComplete() = items.all { it.searchResult.value != SearchResult.Searching } &&
        items.any { it.searchResult.value is SearchResult.Success }

    fun migrateMangas() {
        migrateMangas(replace = true)
    }

    fun copyMangas() {
        migrateMangas(replace = false)
    }

    fun cancelMigrate() {
        migrateJob?.cancel()
    }

    fun migrateNow(mangaId: Long, replace: Boolean) {
        val item = items.find { it.manga.id == mangaId } ?: return
        val target = (item.searchResult.value as? SearchResult.Success)?.manga ?: return
        viewModelScope.launchIO {
            try {
                migrateManga(current = item.manga, target = target, replace = replace)
                removeManga(mangaId)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                logcat(LogPriority.WARN, throwable = e)
            }
        }
    }

    fun migrateMangas(replace: Boolean) {
        migrateJob = viewModelScope.launchIO {
            state.update { it.copy(dialog = Dialog.Progress(0f)) }
            val items = items
            try {
                items.forEachIndexed { index, manga ->
                    try {
                        val target = (manga.searchResult.value as? SearchResult.Success)?.manga
                        if (target != null) {
                            migrateManga(current = manga.manga, target = target, replace = replace)
                        }
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        logcat(LogPriority.WARN, throwable = e)
                    }
                    state.update {
                        it.copy(dialog = Dialog.Progress((index.toFloat() / items.size).coerceAtMost(1f)))
                    }
                }
                navigateBack()
            } finally {
                state.update { it.copy(dialog = null) }
                migrateJob = null
            }
        }
    }

    fun removeManga(mangaId: Long) {
        state.update { state ->
            val item = state.items.find { it.manga.id == mangaId } ?: return@update state
            item.migrationScope.cancel()
            state.copy(items = (state.items - item).toPersistentList())
        }
        updateMigrationProgress()
    }

    fun useMangaForMigration(mangaId: Long, targetMangaId: Long) {
        val item = items.find { it.manga.id == mangaId } ?: return
        viewModelScope.launchIO {
            item.searchResult.value = SearchResult.Searching
            updateMigrationProgress()
            val targetManga = getManga.await(targetMangaId)
            if (targetManga != null) {
                sourceManager.get(targetManga.source)?.let { fetchChapters(targetManga, it) }
                val successResult = targetManga.toSuccessSearchResult()
                item.searchResult.value = successResult
            } else {
                item.searchResult.value = SearchResult.NotFound
            }
            updateMigrationProgress()
        }
    }

    private suspend fun navigateBack() {
        navigateBackChannel.send(Unit)
    }

    private suspend fun Manga.toSuccessSearchResult(): SearchResult.Success {
        val chapterInfo = getChapterInfo(this)
        return SearchResult.Success(
            manga = this,
            chapterCount = chapterInfo.chapterCount,
            latestChapter = chapterInfo.latestChapter,
            source = sourceManager.getOrStub(source).getNameForMangaInfo(preferences),
        )
    }

    override fun onCleared() {
        super.onCleared()
        items.forEach {
            it.migrationScope.cancel()
        }
    }

    fun showMigrateDialog(copy: Boolean) {
        state.update { state ->
            state.copy(
                dialog = Dialog.Migrate(
                    copy = copy,
                    totalCount = items.size,
                    skippedCount = items.count {
                        it.searchResult.value == SearchResult.Searching ||
                            it.searchResult.value == SearchResult.NotFound
                    },
                ),
            )
        }
    }

    fun showExitDialog() {
        state.update {
            it.copy(dialog = Dialog.Exit)
        }
    }

    fun dismissDialog() {
        state.update { it.copy(dialog = null) }
    }

    data class ChapterInfo(
        val latestChapter: Double?,
        val chapterCount: Int,
    )

    sealed interface Dialog {
        data class Migrate(val copy: Boolean, val totalCount: Int, val skippedCount: Int) : Dialog
        data class Progress(@FloatRange(from = 0.0, to = 1.0) val progress: Float) : Dialog
        data object Exit : Dialog
    }

    data class State(
        val items: ImmutableList<MigratingManga> = persistentListOf(),
        val finishedCount: Int = 0,
        val migrationComplete: Boolean = false,
        val dialog: Dialog? = null,
    )
}
