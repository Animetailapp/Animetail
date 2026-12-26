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
import mihon.feature.migration.list.models.MigratingAnime
import mihon.feature.migration.list.search.SearchAction
import mihon.feature.migration.list.search.SmartAnimeSourceSearchEngine

data class AnimeMigrationListState(
    val items: List<MigratingAnime> = emptyList(),
    val finishedCount: Int = 0,
    val isMigrationComplete: Boolean = false,
    val isMigrating: Boolean = false,
    val migrationProgress: Float = Float.NaN,
    val copyMode: Boolean = false,
)

class AnimeMigrationListViewModel(
    extraSearchParams: String? = null,
    private val searchAction: SearchAction<MediaEntry>,
    private val sourceNameResolver: (Long) -> String = { it.toString() },
    private val statsResolver: (MediaEntry) -> Pair<Int, Double?> = { 0 to null },
    private val onMigrateItem: suspend (source: MediaEntry, target: MediaEntry, copy: Boolean) -> Unit = { _, _, _ -> },
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val searchEngine = SmartAnimeSourceSearchEngine(extraSearchParams = extraSearchParams)

    private val _state = MutableStateFlow(AnimeMigrationListState())
    val state: StateFlow<AnimeMigrationListState> = _state.asStateFlow()

    fun startSearch(entries: List<MediaEntry>, deepSearch: Boolean = false) {
        val migratingItems = entries.map { entry ->
            val (count, latest) = statsResolver(entry)
            MigratingAnime(
                anime = entry,
                episodeCount = count,
                latestEpisode = latest,
                source = sourceNameResolver(entry.sourceId),
                parentContext = scope.coroutineContext,
            )
        }
        _state.value = AnimeMigrationListState(items = migratingItems)

        migratingItems.forEach { item ->
            item.migrationScope.launch {
                val match = runCatching {
                    if (deepSearch) {
                        searchEngine.searchDeep(searchAction, item.anime.title)
                    } else {
                        searchEngine.searchRegular(searchAction, item.anime.title)
                    }
                }.getOrNull()

                if (match != null) {
                    val (count, latest) = statsResolver(match)
                    item.searchResult.value = MigratingAnime.SearchResult.Success(
                        anime = match,
                        episodeCount = count,
                        latestEpisode = latest,
                        source = sourceNameResolver(match.sourceId),
                    )
                } else {
                    item.searchResult.value = MigratingAnime.SearchResult.NotFound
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

    fun skipEntry(animeId: Long) {
        _state.update { current ->
            val updated = current.items.filterNot { it.anime.id == animeId }
            current.copy(
                items = updated,
                isMigrationComplete = updated.isEmpty() || current.finishedCount >= updated.size,
            )
        }
    }

    fun migrateSingle(animeId: Long, copy: Boolean) {
        val item = _state.value.items.firstOrNull { it.anime.id == animeId } ?: return
        val result = item.searchResult.value as? MigratingAnime.SearchResult.Success ?: return
        scope.launch {
            onMigrateItem(item.anime, result.anime, copy)
            skipEntry(animeId)
        }
    }

    fun migrateAll(copy: Boolean) {
        val snapshot = _state.value.items
        val targets = snapshot.mapNotNull { item ->
            val result = item.searchResult.value as? MigratingAnime.SearchResult.Success ?: return@mapNotNull null
            item to result
        }
        if (targets.isEmpty()) return

        _state.update { it.copy(isMigrating = true, copyMode = copy, migrationProgress = 0f) }
        scope.launch {
            targets.forEachIndexed { index, (item, result) ->
                onMigrateItem(item.anime, result.anime, copy)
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
