package eu.kanade.tachiyomi.ui.download.library

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * State and handlers of the list of downloaded titles: which media is shown, the search, the selection and the
 * delete dialog. Reset by [rememberDownloadedTitlesController] whenever the media changes.
 */
internal class DownloadedTitlesController(
    private val viewModel: DownloadedTitlesViewModel,
    private val refreshScope: CoroutineScope,
    val batch: DownloadBatchActions,
    animeState: MutableState<Boolean>,
    queryState: MutableState<String?>,
    private val selectionState: MutableState<LongArray>,
    private val visibleState: MutableState<List<Long>>,
    private val allState: MutableState<List<DownloadedTitle>>,
    private val refreshingState: MutableState<Boolean>,
    deleteTargetsState: MutableState<List<DownloadedTitle>>,
    deletingAllState: MutableState<Boolean>,
    val selected: Set<Long>,
    private val indexing: Boolean,
    val queued: Int,
) {
    var anime by animeState
        private set
    var query by queryState
        private set
    var deleteTargets by deleteTargetsState
        private set
    var deletingAll by deletingAllState
        private set

    private var selection by selectionState
    private var visible by visibleState
    private var all by allState
    private var refreshing by refreshingState

    val selecting get() = selected.isNotEmpty()
    val tabsEnabled get() = !selecting && !batch.busy
    val loadingIndicator get() = indexing || refreshing
    val canRefresh get() = !indexing && !refreshing
    val canSelectAll get() = visible.isNotEmpty()
    val canDeleteAll get() = all.isNotEmpty() && !batch.busy

    /** Selects the visible titles that aren't yet; null when they all are. */
    val selectMissing: (() -> Unit)?
        get() = visible.takeIf { ids -> ids.any { it !in selected } }?.let { ids ->
            { selection = (selected + ids).toLongArray() }
        }

    fun selectMedia(anime: Boolean) {
        this.anime = anime
    }

    fun changeQuery(query: String?) {
        this.query = query
    }

    fun clearSelection() {
        selection = LongArray(0)
    }

    fun selectAllVisible() {
        selection = visible.toLongArray()
    }

    fun toggle(id: Long) {
        selection = if (id in selected) selection.filterNot { it == id }.toLongArray() else selection + id
    }

    /** Takes what the catalog shows and drops from the selection the titles that are gone. */
    fun onCatalog(titles: List<DownloadedTitle>, visibleIds: List<Long>) {
        all = titles
        visible = visibleIds
        val remaining = selection.filter { id -> titles.any { it.id == id } }.toLongArray()
        if (remaining.size != selection.size) selection = remaining
    }

    fun refresh() {
        if (!canRefresh) return
        refreshing = true
        viewModel.refresh(anime)
        refreshScope.launch {
            try {
                viewModel.awaitIndex(anime)
            } finally {
                refreshing = false
            }
        }
    }

    fun castSelection() = batch.cast(resolveSelection(), ::clearSelection)

    fun playSelection(external: Boolean) {
        batch.play(external, resolveSelection(), ::clearSelection)
    }

    fun finishSelection(finished: Boolean) {
        batch.finish(anime, finished, resolveSelection(), ::clearSelection)
    }

    fun requestDeleteSelected() {
        deleteTargets = all.filter { it.id in selected }
    }

    fun requestDeleteAll() {
        deletingAll = true
        deleteTargets = all
    }

    fun dismissDelete() {
        deleteTargets = emptyList()
        deletingAll = false
    }

    fun confirmDelete() {
        val ids = deleteTargets.map { it.id }
        val media = anime
        batch.delete(media, { viewModel.downloadedSelection(media, ids) }, ::clearSelection)
        dismissDelete()
    }

    private fun resolveSelection(): suspend () -> Map<Long, List<Long>> {
        val media = anime
        val ids = selection.toList()
        return { viewModel.downloadedSelection(media, ids) }
    }
}

@Composable
internal fun rememberDownloadedTitlesController(
    viewModel: DownloadedTitlesViewModel,
    initialAnime: Boolean,
): DownloadedTitlesController {
    val animeState = rememberSaveable { mutableStateOf(initialAnime) }
    val anime = animeState.value
    val queryState = rememberSaveable { mutableStateOf<String?>(null) }
    val selectionState = rememberSaveable(anime) { mutableStateOf(LongArray(0)) }
    val visibleState = remember(anime) { mutableStateOf(emptyList<Long>()) }
    val allState = remember(anime) { mutableStateOf(emptyList<DownloadedTitle>()) }
    val refreshingState = remember(anime) { mutableStateOf(false) }
    val deleteTargetsState = remember { mutableStateOf<List<DownloadedTitle>>(emptyList()) }
    val deletingAllState = remember { mutableStateOf(false) }
    val indexing by viewModel.indexing(anime).collectAsStateWithLifecycle()
    val queued by viewModel.queueSize.collectAsStateWithLifecycle(initialValue = 0)
    val selected = remember(selectionState.value) { selectionState.value.toSet() }
    val controller = DownloadedTitlesController(
        viewModel = viewModel,
        refreshScope = rememberCoroutineScope(),
        batch = rememberDownloadBatchActions(viewModel, anime),
        animeState = animeState,
        queryState = queryState,
        selectionState = selectionState,
        visibleState = visibleState,
        allState = allState,
        refreshingState = refreshingState,
        deleteTargetsState = deleteTargetsState,
        deletingAllState = deletingAllState,
        selected = selected,
        indexing = indexing,
        queued = queued,
    )
    BackHandler(controller.selecting, controller::clearSelection)
    return controller
}
