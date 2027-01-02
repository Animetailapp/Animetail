package eu.kanade.tachiyomi.ui.download.library

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.presentation.download.library.title.DownloadItemActions
import eu.kanade.presentation.download.library.title.DownloadItemMetadataReader
import eu.kanade.tachiyomi.ui.download.library.domain.selectionInPlaybackOrder
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitleDetails
import eu.kanade.tachiyomi.ui.download.library.model.DownloadsState

/**
 * State and handlers of the screen of one downloaded title: its items, the selection (kept in playback order) and the
 * delete dialog of the selection.
 */
internal class DownloadedTitleController(
    private val viewModel: DownloadedTitlesViewModel,
    val batch: DownloadBatchActions,
    private val anime: Boolean,
    private val titleId: Long,
    val state: DownloadsState<DownloadedTitleDetails?>,
    private val selectionState: MutableState<LongArray>,
    private val visibleState: MutableState<List<Long>>,
    deleteSelectionState: MutableState<Boolean>,
    val selected: Set<Long>,
    val orderedSelection: List<Long>,
    onOpenTitle: () -> Unit,
) {
    var deleteSelection by deleteSelectionState
        private set

    private var selection by selectionState
    private var visible by visibleState

    val details get() = (state as? DownloadsState.Ready)?.data
    val selecting get() = selected.isNotEmpty()

    /** Selects the visible items that aren't yet; null when they all are. */
    val selectMissing: (() -> Unit)?
        get() = visible.takeIf { ids -> ids.any { it !in selected } }?.let { ids ->
            { selection = (selected + ids).toLongArray() }
        }

    val canSelectAll get() = visible.isNotEmpty()

    val metadataReader = DownloadItemMetadataReader(
        readDuration = viewModel::videoDuration,
        readVideoMetadata = viewModel::videoMetadata,
        readChapterPageCount = viewModel::chapterPageCount,
        readThumbnail = viewModel::downloadedThumbnail,
        getCachedThumbnail = viewModel::cachedThumbnail,
    )

    val itemActions = DownloadItemActions(
        onOpen = { item, external -> batch.open(anime, titleId, item, external) },
        onCast = if (batch.castEnabled && anime) {
            { item -> batch.cast(resolve = { mapOf(titleId to listOf(item.id)) }, onDispatched = {}) }
        } else {
            null
        },
        onCastAll = if (batch.castEnabled && anime) {
            {
                batch.cast(
                    resolve = { mapOf(titleId to details?.items.orEmpty().map { it.id }) },
                    onDispatched = {},
                    askSingle = false,
                )
            }
        } else {
            null
        },
        onToggleFinished = { item -> batch.update(anime, titleId, item, bookmark = false) },
        onToggleBookmark = { item -> batch.update(anime, titleId, item, bookmark = true) },
        onToggleSelection = ::toggle,
        onOpenTitle = onOpenTitle,
        onDelete = { ids -> viewModel.delete(anime, titleId, ids) },
        onKeepVideo = { ids, keep -> viewModel.keepVideos(titleId, ids, keep) },
    )

    fun clearSelection() {
        selection = LongArray(0)
    }

    fun selectAllVisible() {
        selection = visible.toLongArray()
    }

    fun onVisible(ids: List<Long>) {
        visible = ids
    }

    fun requestDeleteSelection() {
        deleteSelection = true
    }

    fun dismissDelete() {
        deleteSelection = false
    }

    fun confirmDelete() {
        if (batch.delete(anime, resolveSelection(), ::clearSelection)) deleteSelection = false
    }

    fun castSelection() = batch.cast(resolveSelection(), ::clearSelection)

    fun playSelection(external: Boolean) {
        batch.play(external, resolveSelection(), ::clearSelection)
    }

    fun finishSelection(finished: Boolean) {
        batch.finish(anime, finished, resolveSelection(), ::clearSelection)
    }

    fun bookmarkSelection(bookmarked: Boolean) {
        batch.bookmark(anime, titleId, selected, bookmarked, ::clearSelection)
    }

    private fun toggle(itemId: Long) {
        selection = if (itemId in selected) {
            selected.filterNot { it == itemId }.toLongArray()
        } else {
            (selected + itemId).toLongArray()
        }
    }

    private fun resolveSelection(): suspend () -> Map<Long, List<Long>> {
        val items = orderedSelection
        return { mapOf(titleId to items) }
    }
}

@Composable
internal fun rememberDownloadedTitleController(
    viewModel: DownloadedTitlesViewModel,
    anime: Boolean,
    titleId: Long,
    onOpenTitle: () -> Unit,
): DownloadedTitleController {
    val state by viewModel.details(anime, titleId).collectAsStateWithLifecycle()
    val selectionState = rememberSaveable(anime, titleId) { mutableStateOf(LongArray(0)) }
    val visibleState = remember(anime, titleId) { mutableStateOf(emptyList<Long>()) }
    val deleteSelectionState = remember { mutableStateOf(false) }
    val loaded = (state as? DownloadsState.Ready)?.data?.items.orEmpty()
    val loadedIds = remember(loaded) { loaded.mapTo(mutableSetOf()) { it.id } }
    val selection = selectionState.value
    val selected = remember(selection, loadedIds) { selection.filterTo(linkedSetOf()) { it in loadedIds } }
    val playbackOrder = remember(loaded) { loaded.map { it.id } }
    val orderedSelection = remember(playbackOrder, selected) { selectionInPlaybackOrder(playbackOrder, selected) }
    val controller = DownloadedTitleController(
        viewModel = viewModel,
        batch = rememberDownloadBatchActions(viewModel, anime),
        anime = anime,
        titleId = titleId,
        state = state,
        selectionState = selectionState,
        visibleState = visibleState,
        deleteSelectionState = deleteSelectionState,
        selected = selected,
        orderedSelection = orderedSelection,
        onOpenTitle = onOpenTitle,
    )
    BackHandler(controller.selecting, controller::clearSelection)
    LaunchedEffect(selected.isEmpty()) {
        if (selected.isEmpty()) controller.dismissDelete()
    }
    return controller
}
