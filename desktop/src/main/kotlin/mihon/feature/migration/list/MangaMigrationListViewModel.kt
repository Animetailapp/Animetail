package mihon.feature.migration.list

import com.animetail.desktop.data.MediaEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mihon.feature.migration.list.models.MigratingManga
import mihon.feature.migration.list.search.SearchAction
import mihon.feature.migration.list.search.SmartSourceSearchEngine

data class MangaMigrationListState(
    val items: List<MigratingManga> = emptyList(),
    val finishedCount: Int = 0,
    val isMigrationComplete: Boolean = false,
    val isMigrating: Boolean = false,
    val migrationProgress: Float = Float.NaN,
    val copyMode: Boolean = false,
)

class MangaMigrationListViewModel(
    extraSearchParams: String? = null,
    private val searchAction: SearchAction<MediaEntry>,
    private val sourceNameResolver: (Long) -> String = { it.toString() },
    private val statsResolver: (MediaEntry) -> Pair<Int, Double?> = { 0 to null },
    private val onMigrateItem: suspend (source: MediaEntry, target: MediaEntry, copy: Boolean) -> Unit = { _, _, _ -> },
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val searchEngine = SmartSourceSearchEngine(extraSearchParams = extraSearchParams)

    private val _state = MutableStateFlow(MangaMigrationListState())
    val state: StateFlow<MangaMigrationListState> = _state.asStateFlow()

    fun startSearch(entries: List<MediaEntry>, deepSearch: Boolean = false) {
        val migratingItems = entries.map { entry ->
            val (count, latest) = statsResolver(entry)
            MigratingManga(
                manga = entry,
                chapterCount = count,
                latestChapter = latest,
                source = sourceNameResolver(entry.sourceId),
                parentContext = scope.coroutineContext,
            )
        }
        _state.value = MangaMigrationListState(items = migratingItems)

        migratingItems.forEach { item ->
            item.migrationScope.launch {
                val match = runCatching {
                    if (deepSearch) {
                        searchEngine.searchDeep(searchAction, item.manga.title)
                    } else {
                        searchEngine.searchRegular(searchAction, item.manga.title)
                    }
                }.getOrNull()

                if (match != null) {
                    val (count, latest) = statsResolver(match)
                    item.searchResult.value = MigratingManga.SearchResult.Success(
                        manga = match,
                        chapterCount = count,
                        latestChapter = latest,
                        source = sourceNameResolver(match.sourceId),
                    )
                } else {
                    item.searchResult.value = MigratingManga.SearchResult.NotFound
                }

                _state.update { current ->
                    val nextFinished = current.finishedCount + 1
                    current.copy(
                        finishedCount = nextFinished,
                        isMigrationComplete = nextFinished >= current.items.size,
                    )
                }
            }
        }
    }

    fun skipEntry(mangaId: Long) {
        _state.update { current ->
            val updated = current.items.filterNot { it.manga.id == mangaId }
            current.copy(
                items = updated,
                isMigrationComplete = updated.isEmpty() || current.finishedCount >= updated.size,
            )
        }
    }

    fun migrateSingle(mangaId: Long, copy: Boolean) {
        val item = _state.value.items.firstOrNull { it.manga.id == mangaId } ?: return
        val result = item.searchResult.value as? MigratingManga.SearchResult.Success ?: return
        scope.launch {
            onMigrateItem(item.manga, result.manga, copy)
            skipEntry(mangaId)
        }
    }

    fun migrateAll(copy: Boolean) {
        val snapshot = _state.value.items
        val targets = snapshot.mapNotNull { item ->
            val result = item.searchResult.value as? MigratingManga.SearchResult.Success ?: return@mapNotNull null
            item to result
        }
        if (targets.isEmpty()) return

        _state.update { it.copy(isMigrating = true, copyMode = copy, migrationProgress = 0f) }
        scope.launch {
            targets.forEachIndexed { index, (item, result) ->
                onMigrateItem(item.manga, result.manga, copy)
                _state.update {
                    it.copy(migrationProgress = (index + 1).toFloat() / targets.size.toFloat())
                }
            }
            _state.update {
                it.copy(
                    items = emptyList(),
                    isMigrating = false,
                    migrationProgress = Float.NaN,
                    isMigrationComplete = true,
                )
            }
        }
    }

    fun dispose() {
        _state.value.items.forEach { it.migrationScope.cancel() }
        scope.cancel()
    }
}
