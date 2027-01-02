package eu.kanade.tachiyomi.ui.updates.manga

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import eu.kanade.core.preference.asState
import eu.kanade.core.util.addOrRemove
import eu.kanade.domain.items.chapter.interactor.SetReadStatus
import eu.kanade.presentation.components.calendar.firstDayOfWeekOf
import eu.kanade.presentation.entries.manga.components.ChapterDownloadAction
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadCache
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload
import eu.kanade.tachiyomi.data.library.manga.MangaLibraryUpdateJob
import eu.kanade.tachiyomi.util.lang.toLocalDate
import eu.kanade.tachiyomi.util.system.workManager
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
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import logcat.LogPriority
import mihon.domain.calendar.DateGroupEntry
import mihon.domain.calendar.groupByDay
import mihon.domain.calendar.itemsInDisplayOrder
import tachiyomi.core.common.preference.TriState
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.core.common.util.lang.launchNonCancellable
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.entries.manga.interactor.GetCustomMangaInfo
import tachiyomi.domain.entries.manga.interactor.GetManga
import tachiyomi.domain.items.chapter.interactor.GetChapter
import tachiyomi.domain.items.chapter.interactor.UpdateChapter
import tachiyomi.domain.items.chapter.model.ChapterUpdate
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.source.manga.service.MangaSourceManager
import tachiyomi.domain.updates.manga.interactor.GetMangaUpdates
import tachiyomi.domain.updates.manga.model.MangaUpdatesWithRelations
import tachiyomi.domain.updates.model.UpdatesQuickFilter
import tachiyomi.domain.updates.model.toBooleanOrNull
import tachiyomi.domain.updates.service.UpdatesPreferences
import java.util.Locale
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class MangaUpdatesViewModel(
    private val context: Context,
    private val sourceManager: MangaSourceManager,
    private val downloadManager: MangaDownloadManager,
    private val downloadCache: MangaDownloadCache,
    private val updateChapter: UpdateChapter,
    private val setReadStatus: SetReadStatus,
    private val getUpdates: GetMangaUpdates,
    private val getManga: GetManga,
    private val getCustomMangaInfo: GetCustomMangaInfo,
    private val getChapter: GetChapter,
    private val libraryPreferences: LibraryPreferences,
    private val updatesPreferences: UpdatesPreferences,
) : ViewModel() {

    val snackbarHostState: SnackbarHostState = SnackbarHostState()

    private val _events: Channel<Event> = Channel(Int.MAX_VALUE)
    val events: Flow<Event> = _events.receiveAsFlow()

    val lastUpdated by libraryPreferences.lastUpdatedTimestamp.asState(viewModelScope)

    // First and last selected index in list
    private val selectedPositions: Array<Int> = arrayOf(-1, -1)
    private val selectedChapterIds = MutableStateFlow(emptySet<Long>())

    private val dialog = MutableStateFlow<Dialog?>(null)

    private val downloadStates = MutableStateFlow(emptyMap<Long, MangaDownload.State>())

    // Progress ticks often, so only the download indicators that read it recompose instead of every tick rebuilding
    // the list
    private val downloadProgress = mutableStateMapOf<Long, Int>()

    init {
        viewModelScope.launchIO {
            downloadManager.statusFlow()
                .catch { logcat(LogPriority.ERROR, it) }
                .collect(this@MangaUpdatesViewModel::updateDownloadState)
        }
        viewModelScope.launchIO {
            downloadManager.progressFlow()
                .catch { logcat(LogPriority.ERROR, it) }
                .collect { downloadProgress[it.chapter.id] = it.progress }
        }
    }

    private fun updateDownloadState(download: MangaDownload) {
        val chapterId = download.chapter.id
        downloadStates.update {
            // Terminal states are derived by the queried item itself, so drop the override instead
            // of letting it outlive reality, e.g. showing a since deleted chapter as downloaded.
            if (download.status == MangaDownload.State.NOT_DOWNLOADED ||
                download.status == MangaDownload.State.DOWNLOADED
            ) {
                it - chapterId
            } else {
                it + (chapterId to download.status)
            }
        }
        if (download.status == MangaDownload.State.DOWNLOADING) {
            downloadProgress[chapterId] = download.progress
        } else {
            downloadProgress.remove(chapterId)
        }
    }

    private val activeFilterCount = getUpdatesItemPreferenceFlow()
        .map { prefs ->
            listOf(
                prefs.filterBookmarked != TriState.DISABLED,
                prefs.filterExcludedScanlators,
                prefs.filterIncludedCategories.isNotEmpty() || prefs.filterExcludedCategories.isNotEmpty(),
            ).count { it }
        }
        .distinctUntilChanged()

    private val updateItems = combine(
        getUpdatesItemPreferenceFlow()
            .distinctUntilChanged()
            .flatMapLatest {
                getUpdates.subscribe(
                    threeMonthsAgo(),
                    unread = if (it.quickFilter == UpdatesQuickFilter.UNSEEN) true else null,
                    started = if (it.quickFilter == UpdatesQuickFilter.STARTED) true else null,
                    bookmarked = it.filterBookmarked.toBooleanOrNull(),
                    hideExcludedScanlators = it.filterExcludedScanlators,
                    includedCategories = it.filterIncludedCategories,
                    excludedCategories = it.filterExcludedCategories,
                ).distinctUntilChanged()
            },
        downloadCache.changes,
        downloadManager.queueState,
    ) { updates, _, _ ->
        updates.toUpdateItems()
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), null)

    // Counted apart from the list so the quick filter doesn't change the number of new chapters
    private val newCount = getUpdates.subscribe(read = false, after = threeMonthsAgo().toEpochMilliseconds())
        .map { it.size }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)

    val state: StateFlow<State> = combine(
        updateItems,
        selectedChapterIds,
        downloadStates,
        dialog,
        combine(activeFilterCount, updatesPreferences.mangaQuickFilter.changes(), newCount, ::Triple),
    ) { items, selectedIds, downloads, dialog, (activeFilterCount, quickFilter, newCount) ->
        State(
            isLoading = items == null,
            activeFilterCount = activeFilterCount,
            quickFilter = quickFilter,
            newCount = newCount,
            items = items.orEmpty().map { item ->
                val downloadState = downloads[item.update.chapterId]
                item.copy(
                    selected = item.update.chapterId in selectedIds,
                    downloadStateProvider = if (
                        downloadState != null && item.downloadStateProvider() != MangaDownload.State.DOWNLOADED
                    ) {
                        { downloadState }
                    } else {
                        item.downloadStateProvider
                    },
                )
            }.filter { it.matches(quickFilter) },
            dialog = dialog,
        )
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), State())

    private fun threeMonthsAgo() = Clock.System.now().minus(3, DateTimeUnit.MONTH, TimeZone.currentSystemDefault())

    // The query already narrows to unread and started; repeating them here keeps the list right in the
    // moment between picking a chip and the query answering. Downloaded is only known here.
    private fun MangaUpdatesItem.matches(filter: UpdatesQuickFilter): Boolean = filter.matches(
        seen = update.read,
        started = update.lastPageRead > 0L,
        downloaded = downloadStateProvider() == MangaDownload.State.DOWNLOADED,
    )

    fun setQuickFilter(filter: UpdatesQuickFilter) {
        updatesPreferences.mangaQuickFilter.set(filter)
    }

    private fun List<MangaUpdatesWithRelations>.toUpdateItems(): List<MangaUpdatesItem> {
        return this
            .map { it.withCustomTitle() }
            .map { update ->
                val activeDownload = downloadManager.getQueuedDownloadOrNull(update.chapterId)
                val downloaded = downloadManager.isChapterDownloaded(
                    update.chapterName,
                    update.scanlator,
                    update.chapterUrl,
                    update.mangaTitle,
                    update.sourceId,
                )
                val downloadState = when {
                    downloaded -> MangaDownload.State.DOWNLOADED
                    activeDownload != null -> activeDownload.status
                    else -> MangaDownload.State.NOT_DOWNLOADED
                }
                MangaUpdatesItem(
                    update = update,
                    downloadStateProvider = { downloadState },
                    downloadProgressProvider = { downloadProgress[update.chapterId] ?: 0 },
                )
            }
    }

    /** Download folders are named after the title shown, not the one the source gives. */
    private fun MangaUpdatesWithRelations.withCustomTitle(): MangaUpdatesWithRelations {
        val customTitle = getCustomMangaInfo.get(mangaId)?.title ?: return this
        return copy(mangaTitle = customTitle)
    }

    fun updateLibrary(): Boolean {
        val started = MangaLibraryUpdateJob.startNow(context)
        viewModelScope.launch {
            _events.send(Event.LibraryUpdateTriggered(started))
        }
        return started
    }

    fun downloadChapters(items: List<MangaUpdatesItem>, action: ChapterDownloadAction) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            when (action) {
                ChapterDownloadAction.START -> {
                    downloadChapters(items)
                    if (items.any { it.downloadStateProvider() == MangaDownload.State.ERROR }) {
                        downloadManager.startDownloads()
                    }
                }

                ChapterDownloadAction.START_NOW -> {
                    val chapterId = items.singleOrNull()?.update?.chapterId ?: return@launch
                    startDownloadingNow(chapterId)
                }

                ChapterDownloadAction.CANCEL -> {
                    val chapterId = items.singleOrNull()?.update?.chapterId ?: return@launch
                    cancelDownload(chapterId)
                }

                ChapterDownloadAction.DELETE -> {
                    deleteChapters(items)
                }
            }
            toggleAllSelection(false)
        }
    }

    private fun startDownloadingNow(chapterId: Long) {
        downloadManager.startDownloadNow(chapterId)
    }

    private fun cancelDownload(chapterId: Long) {
        val activeDownload = downloadManager.getQueuedDownloadOrNull(chapterId) ?: return
        downloadManager.cancelQueuedDownloads(listOf(activeDownload))
        updateDownloadState(activeDownload.apply { status = MangaDownload.State.NOT_DOWNLOADED })
    }

    /**
     * Mark the selected updates list as read/unread.
     * @param updates the list of selected updates.
     * @param read whether to mark chapters as read or unread.
     */
    fun markUpdatesRead(updates: List<MangaUpdatesItem>, read: Boolean) {
        viewModelScope.launchIO {
            setReadStatus.await(
                read = read,
                chapters = updates
                    .mapNotNull { getChapter.await(it.update.chapterId) }
                    .toTypedArray(),
            )
        }
        toggleAllSelection(false)
    }

    /**
     * Bookmarks the given list of chapters.
     * @param updates the list of chapters to bookmark.
     */
    fun bookmarkUpdates(updates: List<MangaUpdatesItem>, bookmark: Boolean) {
        viewModelScope.launchIO {
            updates
                .filterNot { it.update.bookmark == bookmark }
                .map { ChapterUpdate(it.update.chapterId) { this.bookmark = bookmark } }
                .let { updateChapter.awaitAll(it) }
        }
        toggleAllSelection(false)
    }

    /**
     * Downloads the given list of chapters with the manager.
     * @param updatesItem the list of chapters to download.
     */
    private fun downloadChapters(updatesItem: List<MangaUpdatesItem>) {
        viewModelScope.launchNonCancellable {
            val groupedUpdates = updatesItem.groupBy { it.update.mangaId }.values
            for (updates in groupedUpdates) {
                val mangaId = updates.first().update.mangaId
                val manga = getManga.await(mangaId) ?: continue
                // Don't download if source isn't available
                sourceManager.get(manga.source) ?: continue
                val chapters = updates.mapNotNull { getChapter.await(it.update.chapterId) }
                downloadManager.downloadChapters(manga, chapters)
            }
        }
    }

    /**
     * Delete selected chapters
     *
     * @param updatesItem list of chapters
     */
    fun deleteChapters(updatesItem: List<MangaUpdatesItem>) {
        viewModelScope.launchNonCancellable {
            updatesItem
                .groupBy { it.update.mangaId }
                .entries
                .forEach { (mangaId, updates) ->
                    val manga = getManga.await(mangaId) ?: return@forEach
                    val source = sourceManager.get(manga.source) ?: return@forEach
                    val chapters = updates.mapNotNull { getChapter.await(it.update.chapterId) }
                    downloadManager.deleteChapters(chapters, manga, source)
                }
        }
        toggleAllSelection(false)
    }

    fun showConfirmDeleteChapters(updatesItem: List<MangaUpdatesItem>) {
        setDialog(Dialog.DeleteConfirmation(updatesItem))
    }

    fun toggleSelection(
        item: MangaUpdatesItem,
        selected: Boolean,
        fromLongPress: Boolean = false,
    ) {
        val items = state.value.itemsInDisplayOrder
        val selectedIndex = items.indexOfFirst { it.update.chapterId == item.update.chapterId }
        if (selectedIndex < 0) return

        // Read selection from its own flow, not the derived items, which lag behind it.
        val currentSelection = selectedChapterIds.value
        if ((item.update.chapterId in currentSelection) == selected) return

        // Off the visible items, not the id set, which can retain ids filtered out of the list
        val firstSelection = items.none { it.selected }
        val newSelection = currentSelection.toHashSet()
        newSelection.addOrRemove(item.update.chapterId, selected)

        if (selected && fromLongPress) {
            if (firstSelection) {
                selectedPositions[0] = selectedIndex
                selectedPositions[1] = selectedIndex
            } else {
                // Try to select the items in-between when possible
                val range: IntRange
                if (selectedIndex < selectedPositions[0]) {
                    range = selectedIndex + 1..<selectedPositions[0]
                    selectedPositions[0] = selectedIndex
                } else if (selectedIndex > selectedPositions[1]) {
                    range = (selectedPositions[1] + 1)..<selectedIndex
                    selectedPositions[1] = selectedIndex
                } else {
                    // Just select itself
                    range = IntRange.EMPTY
                }

                range.forEach { newSelection.add(items[it].update.chapterId) }
            }
        } else if (!fromLongPress) {
            if (!selected) {
                if (selectedIndex == selectedPositions[0]) {
                    selectedPositions[0] = items.indexOfFirst { it.update.chapterId in newSelection }
                } else if (selectedIndex == selectedPositions[1]) {
                    selectedPositions[1] = items.indexOfLast { it.update.chapterId in newSelection }
                }
            } else {
                if (selectedIndex < selectedPositions[0]) {
                    selectedPositions[0] = selectedIndex
                } else if (selectedIndex > selectedPositions[1]) {
                    selectedPositions[1] = selectedIndex
                }
            }
        }

        selectedChapterIds.update { newSelection }
    }

    /** Selects or deselects every update of a group at once, as one tap on its card. */
    fun toggleGroupSelection(group: List<MangaUpdatesItem>, selected: Boolean) {
        val groupIds = group.map { it.update.chapterId }
        selectedChapterIds.update { current -> if (selected) current + groupIds else current - groupIds.toSet() }

        val items = state.value.itemsInDisplayOrder
        val selectedIds = selectedChapterIds.value
        selectedPositions[0] = items.indexOfFirst { it.update.chapterId in selectedIds }
        selectedPositions[1] = items.indexOfLast { it.update.chapterId in selectedIds }
    }

    fun toggleAllSelection(selected: Boolean) {
        val ids = if (selected) state.value.items.map { it.update.chapterId }.toSet() else emptySet()
        selectedChapterIds.update { ids }

        selectedPositions[0] = -1
        selectedPositions[1] = -1
    }

    fun invertSelection() {
        val current = selectedChapterIds.value
        val ids = state.value.items
            .map { it.update.chapterId }
            .filterNot { it in current }
            .toSet()
        selectedChapterIds.update { ids }

        selectedPositions[0] = -1
        selectedPositions[1] = -1
    }

    fun setDialog(dialog: Dialog?) {
        this.dialog.update { dialog }
    }

    fun resetNewUpdatesCount() {
        libraryPreferences.newMangaUpdatesCount.set(0)
    }

    private fun getUpdatesItemPreferenceFlow(): Flow<ItemPreferences> {
        return combine(
            updatesPreferences.filterBookmarked.changes(),
            updatesPreferences.filterExcludedScanlators.changes(),
            updatesPreferences.filterIncludedCategories.changes(),
            updatesPreferences.filterExcludedCategories.changes(),
            updatesPreferences.mangaQuickFilter.changes(),
        ) {
            @Suppress("UNCHECKED_CAST")
            ItemPreferences(
                filterBookmarked = it[0] as TriState,
                filterExcludedScanlators = it[1] as Boolean,
                filterIncludedCategories = it[2] as List<Long>,
                filterExcludedCategories = it[3] as List<Long>,
                quickFilter = it[4] as UpdatesQuickFilter,
            )
        }
    }

    fun showFilterDialog() {
        dialog.update { Dialog.FilterSheet }
    }

    @Immutable
    private data class ItemPreferences(
        val filterBookmarked: TriState,
        val filterExcludedScanlators: Boolean,
        val filterIncludedCategories: List<Long>,
        val filterExcludedCategories: List<Long>,
        val quickFilter: UpdatesQuickFilter,
    )

    @Immutable
    data class State(
        val isLoading: Boolean = true,
        val activeFilterCount: Int = 0,
        val items: List<MangaUpdatesItem> = listOf(),
        val quickFilter: UpdatesQuickFilter = UpdatesQuickFilter.ALL,
        val newCount: Int = 0,
        val dialog: Dialog? = null,
    ) {
        val selected = items.filter { it.selected }
        val selectionMode = selected.isNotEmpty()

        val firstDayOfWeek: DayOfWeek = firstDayOfWeekOf(Locale.getDefault())

        val uiModel: List<DateGroupEntry<MangaUpdatesItem>> by lazy {
            groupByDay(
                items = items,
                dateOf = { it.update.dateFetch.toLocalDate() },
                entryOf = { it.update.mangaId },
                firstDayOfWeek = firstDayOfWeek,
            )
        }

        /** The items in the order the grid draws them, which range selection follows. */
        val itemsInDisplayOrder: List<MangaUpdatesItem> by lazy { uiModel.itemsInDisplayOrder() }
    }

    sealed interface Dialog {
        data class DeleteConfirmation(val toDelete: List<MangaUpdatesItem>) : Dialog
        data object FilterSheet : Dialog
    }

    sealed interface Event {
        data object InternalError : Event
        data class LibraryUpdateTriggered(val started: Boolean) : Event
    }
}

@Immutable
data class MangaUpdatesItem(
    val update: MangaUpdatesWithRelations,
    val downloadStateProvider: () -> MangaDownload.State,
    val downloadProgressProvider: () -> Int,
    val selected: Boolean = false,
)
