package eu.kanade.tachiyomi.ui.download

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.AppBar
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import logcat.LogPriority
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import tachiyomi.core.common.util.lang.withIOContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.collectAsState
import java.text.NumberFormat

@Composable
fun DownloadedTitleScreen(anime: Boolean, id: Long) {
    val viewModel = metroViewModel<DownloadedTitlesViewModel>()
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val missing = stringResource(TLMR.strings.downloads_file_missing)
    val openError = stringResource(TLMR.strings.downloads_open_error)
    val actionError = stringResource(MR.strings.internal_error)
    val batch = rememberDownloadBatchActions(viewModel, anime)
    val castEnabled = batch.castEnabled
    var opening by remember { mutableStateOf(false) }
    val state by viewModel.details(anime, id).collectAsStateWithLifecycle()
    var selection by rememberSaveable(anime, id) { mutableStateOf(LongArray(0)) }
    var visible by remember(anime, id) { mutableStateOf(emptyList<Long>()) }
    var deleteSelection by remember { mutableStateOf(false) }
    val details = (state as? DownloadsState.Ready)?.data
    val loaded = details?.items.orEmpty()
    val gridState = rememberLazyGridState()
    val surface = MaterialTheme.colorScheme.surface
    val loadedIds = remember(loaded) { loaded.mapTo(mutableSetOf()) { it.id } }
    val selected = remember(selection, loadedIds) { selection.filterTo(linkedSetOf()) { it in loadedIds } }
    val orderedSelection = selected.toList()
    val resolve = suspend { mapOf(id to orderedSelection) }
    val clear = { selection = LongArray(0) }
    val toggle = { itemId: Long ->
        selection = if (itemId in selected) {
            selected.filterNot { it == itemId }.toLongArray()
        } else {
            (selected + itemId).toLongArray()
        }
    }
    BackHandler(selected.isNotEmpty(), clear)

    fun runDownloadAction(errorMessage: String, action: suspend () -> Unit) {
        if (opening) return
        opening = true
        scope.launch {
            try {
                action()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                logcat(LogPriority.ERROR, error)
                snackbar.showSnackbar(errorMessage)
            } finally {
                opening = false
            }
        }
    }

    fun openItem(item: DownloadedItem, external: Boolean? = null) {
        runDownloadAction(openError) {
            if (!withIOContext { viewModel.isOnDisk(anime, id, item.id) }) {
                viewModel.refresh(anime)
                snackbar.showSnackbar(missing)
            } else if (anime) {
                val useExternal = external ?: context.appGraph.playerPreferences.alwaysUseExternalPlayer().get()
                MainActivity.startPlayerActivity(context, id, item.id, useExternal)
            } else {
                context.startActivity(ReaderActivity.newIntent(context, id, item.id))
            }
        }
    }

    fun updateItem(item: DownloadedItem, bookmark: Boolean) {
        runDownloadAction(actionError) {
            val updated = withIOContext {
                if (bookmark) viewModel.updateBookmark(anime, id, item) else viewModel.updateFinished(anime, id, item)
            }
            if (!updated) snackbar.showSnackbar(actionError)
        }
    }

    Scaffold(
        topBar = {
            if (selected.isNotEmpty()) {
                DownloadSelectionToolbar(
                    count = selected.size,
                    busy = opening || batch.busy,
                    onClear = clear,
                    onSelectAll = visible.takeIf { ids -> ids.any { it !in selected } }?.let { ids ->
                        { selection = (selected + ids).toLongArray() }
                    },
                    onDelete = { deleteSelection = true },
                    onCast = if (anime && batch.castEnabled) ({ batch.cast(resolve, clear) }) else null,
                    onPlayback = if (anime) ({ external -> batch.play(external, resolve, clear) }) else null,
                    onFinished = { finished -> batch.finish(anime, finished, resolve, clear) },
                    onBookmark = { bookmarked -> batch.bookmark(anime, id, selected, bookmarked, clear) },
                    anime = anime,
                )
            } else {
                AppBar(
                    title = stringResource(TLMR.strings.downloads_library_title),
                    modifier = if (details != null) Modifier.downloadArtworkToolbar(gridState, surface) else Modifier,
                    backgroundColor = if (details != null) Color.Transparent else null,
                    navigateUp = { navigator.pop() },
                    actions = {
                        if (visible.isNotEmpty()) {
                            IconButton(
                                onClick = { selection = visible.toLongArray() },
                                enabled =
                                !opening && !batch.busy,
                            ) {
                                Icon(Icons.Outlined.SelectAll, stringResource(MR.strings.action_select_all))
                            }
                        }
                    },
                )
            }
        },
        snackbarHost = {
            Box(contentAlignment = Alignment.BottomCenter) {
                SnackbarHost(snackbar)
                SnackbarHost(batch.snackbar)
            }
        },
    ) { padding ->
        val contentPadding = if (details == null) padding else PaddingValues(bottom = padding.calculateBottomPadding())
        Box(
            modifier = Modifier.fillMaxSize().padding(contentPadding).consumeWindowInsets(contentPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (val result = state) {
                DownloadsState.Loading -> LoadingScreen()

                DownloadsState.Failed -> DownloadsLoadError(viewModel::retry)

                is DownloadsState.Ready -> {
                    val details = result.data
                    if (details == null) {
                        EmptyScreen(TLMR.strings.downloads_library_empty)
                    } else {
                        DownloadedItems(
                            details = details,
                            anime = anime,
                            gridState = gridState,
                            toolbarInset = padding.calculateTopPadding(),
                            opening = opening || batch.busy,
                            selected = selected,
                            onToggle = toggle,
                            onVisible = { visible = it },
                            onOpen = ::openItem,
                            onCast = if (castEnabled && anime) {
                                { item -> batch.cast(resolve = { mapOf(id to listOf(item.id)) }, onDispatched = {}) }
                            } else {
                                null
                            },
                            onCastAll = if (castEnabled && anime) {
                                {
                                    batch.cast(
                                        resolve = { mapOf(id to details.items.asReversed().map { it.id }) },
                                        onDispatched = {},
                                        askSingle = false,
                                    )
                                }
                            } else {
                                null
                            },
                            onUpdateItem = ::updateItem,
                            readDuration = viewModel::videoDuration,
                            readVideoMetadata = viewModel::videoMetadata,
                            readChapterPageCount = viewModel::chapterPageCount,
                            readDownloadedThumbnail = viewModel::downloadedThumbnail,
                            getCachedDownloadedThumbnail = viewModel::cachedThumbnail,
                            onDetails = { navigator.push(if (anime) AnimeRoute(id) else MangaRoute(id)) },
                            onDelete = { ids -> viewModel.delete(anime, id, ids) },
                        )
                    }
                }
            }
        }
    }
    if (deleteSelection && orderedSelection.isNotEmpty()) {
        DeleteDownloadSelectionDialog(
            title = stringResource(TLMR.strings.downloads_delete_selected),
            summary = downloadCountText(anime, orderedSelection.size),
            onDismiss = { deleteSelection = false },
            onDelete = {
                batch.delete(anime, resolve, clear)
                deleteSelection = false
            },
        )
    }
}

@Composable
private fun DownloadedItems(
    details: DownloadedTitleDetails,
    anime: Boolean,
    gridState: LazyGridState,
    toolbarInset: Dp,
    opening: Boolean,
    selected: Set<Long>,
    onToggle: (Long) -> Unit,
    onVisible: (List<Long>) -> Unit,
    onOpen: (DownloadedItem, Boolean?) -> Unit,
    onCast: ((DownloadedItem) -> Unit)?,
    onCastAll: (() -> Unit)?,
    onUpdateItem: (DownloadedItem, Boolean) -> Unit,
    readDuration: suspend (DownloadedFile) -> Long?,
    readVideoMetadata: suspend (DownloadedFile) -> DownloadedVideoMetadata?,
    readChapterPageCount: suspend (DownloadedFile) -> Int?,
    readDownloadedThumbnail: suspend (DownloadedFile) -> String?,
    getCachedDownloadedThumbnail: (DownloadedFile) -> String?,
    onDetails: () -> Unit,
    onDelete: (Set<Long>) -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf(DownloadedItemFilter.All) }
    var itemOrder by rememberSaveable { mutableStateOf(DownloadedItemOrder.Source) }
    var pendingDelete by remember { mutableStateOf<List<DownloadedItem>>(emptyList()) }
    var showItemDetails by remember { mutableStateOf<Long?>(null) }

    val unfinished = details.items.filterNot { it.finished }
    val next = unfinished.filter { it.started }.maxByOrNull { it.position }
        ?: (unfinished.ifEmpty { details.items }).minWithOrNull(
            compareBy<DownloadedItem> { it.number ?: Double.POSITIVE_INFINITY }
                .thenByDescending { it.sourceOrder },
        )
    val finished = details.items.filter { it.finished }
    val items = remember(details.items, filter, itemOrder) {
        val visible = when (filter) {
            DownloadedItemFilter.All -> details.items
            DownloadedItemFilter.Unfinished -> details.items.filterNot { it.finished }
            DownloadedItemFilter.Started -> details.items.filter { it.started && !it.finished }
            DownloadedItemFilter.Finished -> details.items.filter { it.finished }
            DownloadedItemFilter.Bookmarked -> details.items.filter { it.bookmarked }
        }
        when (itemOrder) {
            DownloadedItemOrder.Source -> visible
            DownloadedItemOrder.NumberAscending -> visible.sortedBy { it.number ?: Double.POSITIVE_INFINITY }
            DownloadedItemOrder.NumberDescending -> visible.sortedByDescending { it.number ?: Double.NEGATIVE_INFINITY }
            DownloadedItemOrder.Modified -> visible.sortedByDescending { it.file?.modifiedAt ?: 0L }
            DownloadedItemOrder.Size -> visible.sortedByDescending { it.file?.bytes ?: -1L }
        }
    }

    val visibleIds = remember(items) { items.map { it.id } }
    SideEffect { onVisible(visibleIds) }

    val preferences = LocalContext.current.appGraph.downloadPreferences
    val layoutPreference = if (anime) preferences.downloadedEpisodeColumns else preferences.downloadedChapterColumns
    val overlayPreference = if (anime) {
        preferences.downloadedEpisodeCardOverlay
    } else {
        preferences.downloadedChapterCardOverlay
    }
    val preferredColumns by layoutPreference.collectAsState()
    val overlay by overlayPreference.collectAsState()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val maxColumns = (maxWidth / (144.dp * LocalDensity.current.fontScale)).toInt().coerceIn(1, 4)
        val gallery = preferredColumns > 0
        val columns = if (gallery) preferredColumns.coerceIn(1, maxColumns) else 1
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item(key = "title", span = { GridItemSpan(maxLineSpan) }) {
                DownloadedTitleHero(
                    details = details,
                    anime = anime,
                    toolbarInset = toolbarInset,
                    next = next,
                    finishedCount = finished.size,
                    opening = opening,
                    onOpen = { item -> onOpen(item, null) },
                    onCastAll = onCastAll,
                    onDetails = onDetails,
                    onDeleteFinished = if (finished.isNotEmpty()) ({ pendingDelete = finished }) else null,
                    onDeleteAll = if (details.items.isNotEmpty()) ({ pendingDelete = details.items }) else null,
                )
            }
            if (details.description?.isNotBlank() == true || details.genres.isNotEmpty()) {
                item(key = "synopsis", span = { GridItemSpan(maxLineSpan) }) {
                    DownloadedTitleSynopsis(details)
                }
            }
            if (details.items.isNotEmpty()) {
                item(key = "filter", span = { GridItemSpan(maxLineSpan) }) {
                    DownloadedItemsHeader(
                        anime = anime,
                        count = items.size,
                        total = details.items.size,
                        filter = filter,
                        preferredColumns = preferredColumns,
                        visibleColumns = columns,
                        maxColumns = maxColumns,
                        onLayout = layoutPreference::set,
                        overlay = overlay,
                        onOverlay = { overlayPreference.set(!overlay) },
                        order = itemOrder,
                        onFilter = { filter = it },
                        onOrder = { itemOrder = it },
                        onReset = {
                            filter = DownloadedItemFilter.All
                            itemOrder = DownloadedItemOrder.Source
                        },
                    )
                }
            }
            if (items.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                    val message = if (details.items.isEmpty()) {
                        TLMR.strings.downloads_no_playable_items
                    } else {
                        MR.strings.no_results_found
                    }
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Surface(
                            modifier = Modifier.downloadDetailContent(),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.large,
                        ) {
                            Column(
                                Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(stringResource(message), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (filter != DownloadedItemFilter.All) {
                                    TextButton(onClick = { filter = DownloadedItemFilter.All }) {
                                        Text(stringResource(TLMR.strings.downloads_show_all_items))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            items(items, key = { it.id }) { item ->
                DownloadedItemRow(
                    item = item,
                    anime = anime,
                    gallery = gallery,
                    compact = columns > 1,
                    overlay = overlay,
                    opening = opening,
                    cover = details.title.cover,
                    resuming = item.id == next?.id && item.started && !item.finished,
                    readDuration = readDuration,
                    readDownloadedThumbnail = readDownloadedThumbnail,
                    getCachedDownloadedThumbnail = getCachedDownloadedThumbnail,
                    selected = item.id in selected,
                    selecting = selected.isNotEmpty(),
                    onSelect = { onToggle(item.id) },
                    onDetails = { showItemDetails = item.id },
                    onOpen = { onOpen(item, null) },
                    onAlternatePlayer = { external -> onOpen(item, external) },
                    onCast = onCast?.let { cast -> { cast(item) } },
                    onToggleFinished = { onUpdateItem(item, false) },
                    onToggleBookmark = { onUpdateItem(item, true) },
                    onDelete = { pendingDelete = listOf(item) },
                )
            }
        }
    }

    if (pendingDelete.isNotEmpty()) {
        DeleteDownloadSelectionDialog(
            title = stringResource(TLMR.strings.downloads_delete_selected),
            summary = pendingDelete.singleOrNull()?.let {
                LocalContext.current.localizedDownloadItemName(it.name, anime)
            } ?: downloadCountText(anime, pendingDelete.size),
            onDismiss = { pendingDelete = emptyList() },
            onDelete = {
                onDelete(pendingDelete.mapTo(mutableSetOf()) { it.id })
                pendingDelete = emptyList()
            },
        )
    }
    details.items.firstOrNull { it.id == showItemDetails }?.let { item ->
        DownloadedItemDetailsSheet(
            item,
            anime,
            details.title,
            readDuration,
            readVideoMetadata,
            readChapterPageCount,
        ) {
            showItemDetails = null
        }
    }
}

@Composable
private fun DownloadedItemsHeader(
    anime: Boolean,
    count: Int,
    total: Int,
    filter: DownloadedItemFilter,
    order: DownloadedItemOrder,
    preferredColumns: Int,
    visibleColumns: Int,
    maxColumns: Int,
    onFilter: (DownloadedItemFilter) -> Unit,
    onOrder: (DownloadedItemOrder) -> Unit,
    onLayout: (Int) -> Unit,
    overlay: Boolean,
    onOverlay: () -> Unit,
    onReset: () -> Unit,
) {
    val filterActive = filter != DownloadedItemFilter.All
    val orderActive = order != DownloadedItemOrder.Source
    val countLabel = if (filterActive) {
        stringResource(TLMR.strings.downloads_showing_items, count, downloadCountText(anime, total))
    } else {
        downloadCountText(anime, count)
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        DownloadsSectionHeader(
            title = stringResource(if (anime) AYMR.strings.downloaded_episodes else MR.strings.downloaded_chapters),
            count = countLabel,
            onReset = onReset.takeIf { orderActive || (filterActive && count > 0) },
            modifier = Modifier.downloadDetailContent().padding(top = 24.dp, bottom = 12.dp),
            controlsPerRow = 3,
        ) {
            DownloadsFilterControl(
                label = stringResource(if (filterActive) filter.label(anime) else TLMR.strings.downloads_item_status),
                icon = Icons.Outlined.FilterList,
                active = filterActive,
                compact = anime,
            ) { close ->
                DownloadedItemFilter.entries.forEach { option ->
                    DownloadsFilterOption(stringResource(option.label(anime)), close, option == filter) {
                        onFilter(option)
                    }
                }
            }
            DownloadsFilterControl(
                label = stringResource(if (orderActive) order.label else MR.strings.action_sort),
                icon = Icons.AutoMirrored.Outlined.Sort,
                active = orderActive,
                compact = anime,
            ) { close ->
                DownloadedItemOrder.entries.forEach { option ->
                    DownloadsFilterOption(stringResource(option.label), close, option == order) {
                        onOrder(option)
                    }
                }
            }
            DownloadsFilterControl(
                label = stringResource(
                    if (anime) TLMR.strings.downloads_episode_view else TLMR.strings.downloads_chapter_view,
                ),
                icon = if (preferredColumns > 0) Icons.Outlined.GridView else Icons.AutoMirrored.Outlined.ViewList,
                active = false,
                compact = true,
            ) { close ->
                DownloadsFilterOption(
                    stringResource(MR.strings.action_display_list),
                    close,
                    selected = preferredColumns == 0,
                ) { onLayout(0) }
                for (columns in 1..maxColumns) {
                    DownloadsFilterOption(
                        stringResource(
                            if (anime) {
                                TLMR.strings.downloads_episodes_per_row
                            } else {
                                TLMR.strings.downloads_chapters_per_row
                            },
                            columns,
                        ),
                        close,
                        selected = preferredColumns > 0 && visibleColumns == columns,
                    ) { onLayout(columns) }
                }
                if (preferredColumns > 0) {
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    DownloadsFilterOption(
                        stringResource(TLMR.strings.downloads_episode_card_overlay),
                        close,
                        selected = overlay,
                        onClick = onOverlay,
                    )
                }
            }
        }
    }
}

@Composable
private fun Modifier.downloadDetailContent(horizontalPadding: Dp = 16.dp): Modifier =
    widthIn(max = 960.dp).fillMaxWidth()
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        .padding(horizontal = horizontalPadding)

private enum class DownloadedItemOrder(val label: StringResource) {
    Source(TLMR.strings.downloads_order_original),
    NumberAscending(TLMR.strings.downloads_order_number_ascending),
    NumberDescending(TLMR.strings.downloads_order_number_descending),
    Modified(TLMR.strings.downloads_order_modified),
    Size(TLMR.strings.downloads_sort_size),
}

private enum class DownloadedItemFilter {
    All,
    Unfinished,
    Started,
    Finished,
    Bookmarked,
    ;

    fun label(anime: Boolean) = when (this) {
        All -> MR.strings.all
        Unfinished -> if (anime) AYMR.strings.action_filter_unseen else MR.strings.action_filter_unread
        Started -> TLMR.strings.downloads_filter_in_progress
        Finished -> if (anime) TLMR.strings.downloads_watched else TLMR.strings.downloads_read
        Bookmarked -> MR.strings.action_filter_bookmarked
    }
}

@Composable
private fun DownloadedTitleHero(
    details: DownloadedTitleDetails,
    anime: Boolean,
    toolbarInset: Dp,
    next: DownloadedItem?,
    finishedCount: Int,
    opening: Boolean,
    onOpen: (DownloadedItem) -> Unit,
    onCastAll: (() -> Unit)?,
    onDetails: () -> Unit,
    onDeleteFinished: (() -> Unit)?,
    onDeleteAll: (() -> Unit)?,
) {
    val ink = if (anime) Color(0xFF09131E) else Color(0xFF1B1123)
    val accent = if (anime) Color(0xFFAFE3FC) else Color(0xFFE5CEF9)
    val surface = MaterialTheme.colorScheme.surface
    Box(Modifier.fillMaxWidth().background(ink), contentAlignment = Alignment.TopCenter) {
        DownloadHeroArtwork(details.title, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to ink.copy(alpha = 0.10f),
                    0.26f to ink.copy(alpha = 0.28f),
                    0.54f to ink.copy(alpha = 0.93f),
                    0.94f to ink,
                    1f to surface,
                ),
            ),
        )
        BoxWithConstraints(Modifier.downloadDetailContent().padding(top = toolbarInset, bottom = 14.dp)) {
            val artworkSpace = (maxWidth * 0.32f).coerceIn(76.dp, 152.dp)
            val coverWidth = (maxWidth * 0.24f).coerceIn(64.dp, 116.dp)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Spacer(Modifier.height(artworkSpace))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = details.title.cover,
                        contentDescription = null,
                        modifier = Modifier.width(coverWidth).height(coverWidth / 0.70f),
                        contentScale = ContentScale.Fit,
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            details.title.title,
                            color = ArtworkForeground,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        val muted = ArtworkForeground.copy(alpha = 0.80f)
                        Text(details.title.sourceName, color = muted, style = MaterialTheme.typography.bodyMedium)
                        val count = downloadCountText(anime, details.title.count)
                        val size = details.title.bytes?.let { downloadSizeText(it) }
                        Text(
                            listOfNotNull(count, size).joinToString(" · "),
                            color = muted,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        if (details.items.isEmpty()) {
                            OutlinedButton(
                                onClick = onDetails,
                                modifier = Modifier.align(Alignment.Start).heightIn(min = 40.dp),
                                shape = MaterialTheme.shapes.medium,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.OpenInNew, null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    stringResource(TLMR.strings.downloads_open_title),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
                if (details.items.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val label = if (anime) {
                            TLMR.strings.downloads_watched_count
                        } else {
                            TLMR.strings.downloads_read_count
                        }
                        Text(
                            stringResource(label, finishedCount, details.items.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                        )
                        LinearProgressIndicator(
                            progress = { finishedCount.toFloat() / details.items.size },
                            modifier = Modifier.weight(1f).height(3.dp).clip(CircleShape),
                            drawStopIndicator = {},
                            gapSize = 0.dp,
                            color = accent,
                            trackColor = accent.copy(alpha = 0.18f),
                        )
                    }
                }
                if (details.items.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (next != null) {
                            Button(
                                onClick = { onOpen(next) },
                                enabled = !opening,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ink),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Icon(if (anime) Icons.Outlined.PlayArrow else Icons.Outlined.Book, null)
                                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                                    val action = when {
                                        next.started && !next.finished -> AYMR.strings.action_continue
                                        anime -> AYMR.strings.action_play
                                        else -> MR.strings.action_read_now
                                    }
                                    Text(stringResource(action), fontWeight = FontWeight.SemiBold)
                                    Text(
                                        LocalContext.current.localizedDownloadItemName(next.name, anime),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        if (onCastAll != null) {
                            IconButton(
                                onClick = onCastAll,
                                enabled = !opening,
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = accent.copy(alpha = 0.12f),
                                    contentColor = accent,
                                ),
                            ) {
                                Icon(Icons.Outlined.Cast, stringResource(TLMR.strings.downloads_cast_all))
                            }
                        }
                        IconButton(
                            onClick = onDetails,
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = accent.copy(alpha = 0.12f),
                                contentColor = accent,
                            ),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.OpenInNew,
                                stringResource(TLMR.strings.downloads_open_title),
                            )
                        }
                        if (onDeleteAll != null) {
                            DownloadedTitleDeleteMenu(opening, onDeleteFinished, onDeleteAll, accent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadedTitleDeleteMenu(
    opening: Boolean,
    onDeleteFinished: (() -> Unit)?,
    onDeleteAll: () -> Unit,
    accent: Color,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, enabled = !opening) {
            Icon(Icons.Outlined.MoreVert, stringResource(TLMR.strings.downloads_more_actions), tint = accent)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            val close = { expanded = false }
            if (onDeleteFinished != null) {
                DownloadsFilterOption(
                    stringResource(TLMR.strings.downloads_delete_finished),
                    close,
                    onClick = onDeleteFinished,
                )
            }
            DownloadsFilterOption(stringResource(TLMR.strings.downloads_delete_all), close, onClick = onDeleteAll)
        }
    }
}

@Composable
private fun DownloadedTitleSynopsis(details: DownloadedTitleDetails) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var truncated by remember(details.description) { mutableStateOf(false) }
    val description = details.description?.takeIf(String::isNotBlank)
    val tagLimit = 6
    val canToggle = truncated || details.genres.size > tagLimit || expanded
    val toggleLabel = stringResource(if (expanded) MR.strings.manga_info_collapse else MR.strings.manga_info_expand)
    val toggleModifier = if (canToggle) {
        Modifier.clickable(role = Role.Button, onClickLabel = toggleLabel) { expanded = !expanded }
    } else {
        Modifier
    }
    Box(Modifier.fillMaxWidth().padding(bottom = 16.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.downloadDetailContent()
                .clip(MaterialTheme.shapes.large)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .then(toggleModifier)
                .padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.heightIn(min = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val heading = if (description != null) {
                    TLMR.strings.downloads_synopsis
                } else {
                    TLMR.strings.downloads_genres
                }
                Text(
                    stringResource(heading),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (canToggle) {
                    val accent = MaterialTheme.colorScheme.primary
                    Text(toggleLabel, color = accent, style = MaterialTheme.typography.labelLarge)
                    Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = accent)
                }
            }
            if (description != null) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (expanded) Int.MAX_VALUE else 5,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { if (!expanded) truncated = it.hasVisualOverflow },
                )
            }
            if (details.genres.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val genres = if (expanded) details.genres else details.genres.take(tagLimit)
                    genres.forEach { genre -> DownloadDetailTag(genre) }
                }
            }
        }
    }
}

@Composable
private fun DownloadDetailTag(text: String) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
        Text(text, Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun DownloadedItemRow(
    item: DownloadedItem,
    anime: Boolean,
    gallery: Boolean,
    compact: Boolean,
    overlay: Boolean,
    opening: Boolean,
    cover: Any,
    resuming: Boolean,
    readDuration: suspend (DownloadedFile) -> Long?,
    readDownloadedThumbnail: suspend (DownloadedFile) -> String?,
    getCachedDownloadedThumbnail: (DownloadedFile) -> String?,
    selected: Boolean,
    selecting: Boolean,
    onSelect: () -> Unit,
    onDetails: () -> Unit,
    onOpen: () -> Unit,
    onAlternatePlayer: (Boolean) -> Unit,
    onCast: (() -> Unit)?,
    onToggleFinished: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDelete: () -> Unit,
) {
    val duration by rememberDownloadDuration(item, anime, readDuration)
    val cachedThumbnail = remember(item.file) { item.file?.let(getCachedDownloadedThumbnail) }
    val extractedThumbnail by rememberDownloadedThumbnail(item.file, cachedThumbnail, readDownloadedThumbnail)
    val artworkPreview = extractedThumbnail ?: item.previewUrl?.takeIf(String::isNotBlank)
    val colors = MaterialTheme.colorScheme
    val itemName = LocalContext.current.localizedDownloadItemName(item.name, anime)
    val fileInfo = listOfNotNull(
        item.file?.let { downloadSizeText(it.bytes) },
        item.scanlator?.takeIf(String::isNotBlank),
    ).joinToString(" · ")
    val statusAndFile: @Composable () -> Unit = {
        val started = item.started && !item.finished
        val status = when {
            started && anime -> stringResource(
                TLMR.strings.downloads_watch_position,
                DateUtils.formatElapsedTime(item.position / 1000),
            )

            started -> stringResource(TLMR.strings.downloads_read_position, item.position + 1)

            else -> stringResource(item.statusLabel(anime))
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                if (item.finished) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                }
                Text(
                    status,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (started) colors.primary else colors.onSurface,
                )
                if (item.bookmarked) {
                    Icon(
                        Icons.Outlined.Bookmark,
                        stringResource(MR.strings.action_filter_bookmarked),
                        modifier = Modifier.size(14.dp),
                        tint = colors.primary,
                    )
                }
            }
            if (fileInfo.isNotBlank()) {
                Text(fileInfo, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
    }
    val actions: @Composable () -> Unit = {
        if (selecting) {
            IconButton(onClick = onSelect, enabled = !opening) {
                Icon(
                    if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    stringResource(TLMR.strings.downloads_select),
                )
            }
        } else {
            DownloadItemMenu(
                anime = anime,
                onDetails = onDetails,
                item = item,
                compactArtwork = gallery && overlay,
                enabled = !opening,
                onOpen = onOpen,
                onAlternatePlayer = onAlternatePlayer,
                onCast = onCast,
                onToggleFinished = onToggleFinished,
                onToggleBookmark = onToggleBookmark,
                onDelete = onDelete,
            )
        }
    }
    val openItem = Modifier.combinedClickable(
        enabled = !opening,
        onClick = if (selecting) onSelect else onOpen,
        onLongClick = onSelect,
        onLongClickLabel = stringResource(TLMR.strings.downloads_select),
    )
    val rowColor = when {
        selected -> colors.secondaryContainer
        resuming -> colors.surfaceContainerHigh
        else -> colors.surfaceContainerLow
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
            color = rowColor,
            shape = MaterialTheme.shapes.large,
            border = if (selected || resuming) {
                BorderStroke(1.dp, colors.primary.copy(alpha = if (selected) 1f else 0.45f))
            } else {
                null
            },
            modifier = Modifier.downloadDetailContent(if (compact) 8.dp else 16.dp)
                .padding(bottom = if (gallery) 14.dp else 8.dp)
                .semantics { this.selected = selected },
        ) {
            if (gallery) {
                Column(openItem) {
                    val durationText = duration?.let { DateUtils.formatElapsedTime(it / 1000) }
                    DownloadedEpisodeArtwork(
                        cover = cover,
                        preview = artworkPreview,
                        title = itemName.takeIf { overlay },
                        duration = durationText.takeIf { overlay },
                        showPlay = anime && !selecting && overlay,
                        showRead = !anime && !selecting && overlay,
                        compact = compact,
                        anime = anime,
                        actions = actions.takeIf { overlay },
                    )
                    Box(Modifier.fillMaxWidth().clip(RectangleShape)) {
                        AsyncImage(
                            model = artworkPreview ?: cover,
                            contentDescription = null,
                            modifier = Modifier.matchParentSize().blur(16.dp),
                            contentScale = ContentScale.Crop,
                        )
                        Box(Modifier.matchParentSize().background(Color(0xB310131A)))
                        Column(Modifier.fillMaxWidth()) {
                            item.videoProgress(duration)?.let { progress ->
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth().height(3.dp),
                                    drawStopIndicator = {},
                                    gapSize = 0.dp,
                                    color = Color(0xFFAFE3FC),
                                    trackColor = Color(0x70000000),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .padding(
                                        start = 14.dp,
                                        top = 8.dp,
                                        bottom = 8.dp,
                                        end = if (overlay) 14.dp else 4.dp,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (!overlay) {
                                        Text(
                                            itemName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (durationText != null) {
                                            Text(
                                                durationText,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    statusAndFile()
                                }
                                if (!overlay) actions()
                            }
                        }
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier.weight(1f).then(openItem).padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (anime) {
                            DownloadedEpisodeThumbnail(
                                item,
                                cover,
                                duration,
                                showPlay = !selecting,
                                preview = artworkPreview,
                            )
                        } else {
                            val thumbnailModifier = Modifier.width(52.dp).aspectRatio(0.70f)
                                .clip(MaterialTheme.shapes.small)
                            DownloadedThumbnailImage(
                                fallback = cover,
                                thumbnail = artworkPreview,
                                modifier = thumbnailModifier,
                                contentScale = ContentScale.Crop,
                            )
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                itemName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            statusAndFile()
                        }
                    }
                    actions()
                }
            }
        }
    }
}

@Composable
private fun DownloadedThumbnailImage(
    fallback: Any,
    thumbnail: Any?,
    modifier: Modifier,
    contentScale: ContentScale,
) {
    var thumbnailFailed by remember(thumbnail) { mutableStateOf(false) }
    Box(
        modifier
            .clip(RectangleShape)
            .background(if (thumbnail == null || thumbnailFailed) Color.Transparent else Color(0xFF101722)),
    ) {
        if (thumbnail == null || thumbnailFailed) {
            AsyncImage(
                model = fallback,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = contentScale,
            )
        }
        if (thumbnail != null && !thumbnailFailed) {
            AsyncImage(
                model = thumbnail,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = contentScale,
                onError = { thumbnailFailed = true },
            )
        }
    }
}

@Composable
private fun DownloadedEpisodeThumbnail(
    item: DownloadedItem,
    cover: Any,
    duration: Long?,
    showPlay: Boolean,
    preview: Any?,
) {
    val colors = MaterialTheme.colorScheme
    val width = if (LocalDensity.current.fontScale > 1.25f) 96.dp else 124.dp
    Box(Modifier.width(width).aspectRatio(16f / 9f).clip(MaterialTheme.shapes.small)) {
        DownloadedThumbnailImage(
            fallback = cover,
            thumbnail = preview,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
        )
        if (showPlay) {
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                shape = CircleShape,
                color = Color(0xBD0B1422),
                contentColor = ArtworkForeground,
            ) {
                Icon(Icons.Outlined.PlayArrow, null, modifier = Modifier.padding(4.dp).size(14.dp))
            }
        }
        duration?.let {
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
                shape = MaterialTheme.shapes.extraSmall,
                color = Color(0xD90B1422),
                contentColor = ArtworkForeground,
            ) {
                Text(
                    DateUtils.formatElapsedTime(it / 1000),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        item.videoProgress(duration)?.let { progress ->
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp),
                drawStopIndicator = {},
                gapSize = 0.dp,
                color = colors.primary,
                trackColor = Color(0x70000000),
            )
        }
    }
}

@Composable
private fun DownloadedEpisodeArtwork(
    cover: Any,
    preview: Any?,
    title: String?,
    duration: String?,
    showPlay: Boolean,
    showRead: Boolean,
    compact: Boolean,
    anime: Boolean,
    actions: (@Composable () -> Unit)?,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val minimum = if (compact) 130.dp else 160.dp
        val minHeight = (94.dp * LocalDensity.current.fontScale).coerceAtLeast(minimum)
        val height = (maxWidth / 1.82f).coerceIn(minHeight, maxOf(minHeight, 240.dp))
        Box(Modifier.fillMaxWidth().height(height).background(Color(0xFF101722))) {
            AsyncImage(
                model = preview ?: cover,
                contentDescription = null,
                modifier = Modifier.matchParentSize().blur(20.dp),
                contentScale = ContentScale.Crop,
            )
            Box(Modifier.matchParentSize().background(Color(0x400B1420)))
            DownloadedThumbnailImage(
                fallback = cover,
                thumbnail = preview,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
            if (title != null) {
                Box(
                    Modifier.matchParentSize().background(
                        Brush.verticalGradient(
                            0.52f to Color.Transparent,
                            0.78f to Color(0x68080D16),
                            1f to Color(0xC0080D16),
                        ),
                    ),
                )
                if (duration != null) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                        shape = MaterialTheme.shapes.small,
                        color = Color(0xA6080D16),
                        contentColor = ArtworkForeground,
                    ) {
                        Text(
                            duration,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                if (actions != null) {
                    Box(Modifier.align(Alignment.TopEnd).padding(0.dp), contentAlignment = Alignment.Center) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = Color(0x8C080D16),
                        ) {}
                        actions()
                    }
                }
                if (showPlay || showRead) {
                    Surface(
                        modifier = Modifier.align(Alignment.Center),
                        shape = CircleShape,
                        color = Color(0x99080D16),
                        contentColor = ArtworkForeground,
                        border = BorderStroke(1.dp, ArtworkForeground.copy(alpha = 0.38f)),
                    ) {
                        Icon(
                            if (showPlay) Icons.Outlined.PlayArrow else Icons.Outlined.Book,
                            null,
                            modifier = Modifier.padding(10.dp).size(20.dp),
                        )
                    }
                }
                Text(
                    title,
                    modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 9.dp),
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = ArtworkForeground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun rememberDownloadDuration(
    item: DownloadedItem,
    anime: Boolean,
    readDuration: suspend (DownloadedFile) -> Long?,
): State<Long?> = produceState(item.durationMs, item.durationMs, item.file) {
    value = item.durationMs ?: item.file?.takeIf { anime }?.let { readDuration(it) }
}

@Composable
private fun rememberDownloadedVideoMetadata(
    file: DownloadedFile?,
    anime: Boolean,
    readMetadata: suspend (DownloadedFile) -> DownloadedVideoMetadata?,
): State<DownloadedVideoMetadata?> = produceState(null, file, anime) {
    value = if (anime) file?.let { readMetadata(it) } else null
}

@Composable
private fun rememberDownloadedChapterPageCount(
    file: DownloadedFile?,
    anime: Boolean,
    readPageCount: suspend (DownloadedFile) -> Int?,
): State<Int?> = produceState(file?.pageCount, file, anime) {
    value = file?.pageCount ?: if (!anime) file?.let { readPageCount(it) } else null
}

@Composable
private fun rememberDownloadedThumbnail(
    file: DownloadedFile?,
    cachedThumbnail: String?,
    readThumbnail: suspend (DownloadedFile) -> String?,
): State<String?> = produceState(cachedThumbnail, file) {
    value = cachedThumbnail ?: file?.let { readThumbnail(it) }
}

@Composable
private fun DownloadDetailsSection(title: String, rows: List<Pair<String, String>>) {
    if (rows.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = colors.primary,
        )
        rows.forEachIndexed { index, (label, value) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    label,
                    modifier = Modifier.weight(0.9f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    value,
                    modifier = Modifier.weight(1.25f),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.End,
                )
            }
            if (index < rows.lastIndex) HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.45f))
        }
    }
}

private fun videoQuality(height: Int): String = when {
    height >= 2160 -> "4K"
    height >= 1440 -> "1440p"
    height >= 1080 -> "1080p"
    height >= 720 -> "720p"
    height >= 480 -> "480p"
    else -> "${height}p"
}

private fun mediaCodecName(mime: String): String = when (mime.lowercase()) {
    "video/avc" -> "H.264 / AVC"
    "video/hevc" -> "H.265 / HEVC"
    "video/av01" -> "AV1"
    "video/x-vnd.on2.vp9", "video/vp9" -> "VP9"
    "video/x-vnd.on2.vp8", "video/vp8" -> "VP8"
    "audio/mp4a-latm" -> "AAC"
    "audio/opus" -> "Opus"
    "audio/flac" -> "FLAC"
    "audio/vorbis" -> "Vorbis"
    else -> mime.substringAfter('/')
}

private fun formatMediaBitrate(bitsPerSecond: Int): String {
    val (value, unit) = if (bitsPerSecond >= 1_000_000) {
        bitsPerSecond / 1_000_000.0 to "Mb/s"
    } else {
        bitsPerSecond / 1_000.0 to "kb/s"
    }
    val formatter = NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 }
    return "${formatter.format(value)} $unit"
}

private fun formatFrameRate(frameRate: Float): String {
    val formatter = NumberFormat.getNumberInstance().apply { maximumFractionDigits = 2 }
    return "${formatter.format(frameRate)} fps"
}

private fun formatSampleRate(sampleRate: Int): String {
    val formatter = NumberFormat.getNumberInstance().apply { maximumFractionDigits = 1 }
    return "${formatter.format(sampleRate / 1000.0)} kHz"
}

@Composable
private fun formatAudioChannels(channels: Int): String {
    val layout = when (channels) {
        1 -> stringResource(TLMR.strings.downloads_audio_mono)
        2 -> stringResource(TLMR.strings.downloads_audio_stereo)
        else -> stringResource(TLMR.strings.downloads_audio_surround)
    }
    return stringResource(TLMR.strings.downloads_audio_channels_value, channels, layout)
}

private fun DownloadedItem.statusLabel(anime: Boolean) = when {
    finished -> if (anime) TLMR.strings.downloads_watched else TLMR.strings.downloads_read
    started -> TLMR.strings.downloads_in_progress
    else -> if (anime) AYMR.strings.action_filter_unseen else MR.strings.action_filter_unread
}

private fun DownloadedItem.videoProgress(duration: Long?): Float? =
    duration?.takeIf { started && !finished && it > 0 }?.let { (position.toFloat() / it).coerceIn(0f, 1f) }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun DownloadedItemDetailsSheet(
    item: DownloadedItem,
    anime: Boolean,
    title: DownloadedTitle,
    readDuration: suspend (DownloadedFile) -> Long?,
    readVideoMetadata: suspend (DownloadedFile) -> DownloadedVideoMetadata?,
    readChapterPageCount: suspend (DownloadedFile) -> Int?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val duration by rememberDownloadDuration(item, anime, readDuration)
    val videoMetadata by rememberDownloadedVideoMetadata(item.file, anime, readVideoMetadata)
    val pageCount by rememberDownloadedChapterPageCount(item.file, anime, readChapterPageCount)
    val preview = item.previewUrl?.takeIf { anime && it.isNotBlank() }
    val progress = if (anime) item.videoProgress(duration) else null
    val file = item.file
    val modified = file?.modifiedAt?.takeIf { it > 0 }?.let {
        DateUtils.formatDateTime(context, it, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME)
    }
    val edition = item.scanlator?.takeIf(String::isNotBlank)
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.align(Alignment.CenterHorizontally).widthIn(max = 600.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (preview == null) {
                    DownloadCover(
                        title.cover,
                        Modifier.width(56.dp).aspectRatio(0.70f).clip(MaterialTheme.shapes.small),
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        context.localizedDownloadItemName(item.name, anime),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(title.title, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
            }
            if (preview != null) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(MaterialTheme.shapes.large)) {
                    DownloadCover(title.cover, Modifier.matchParentSize())
                    AsyncImage(
                        model = preview,
                        contentDescription = null,
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = colors.surfaceContainerHigh,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DownloadDetailTag(stringResource(item.statusLabel(anime)))
                        if (item.bookmarked) DownloadDetailTag(stringResource(MR.strings.action_filter_bookmarked))
                        file?.let { DownloadDetailTag(downloadSizeText(it.bytes)) }
                        duration?.let { DownloadDetailTag(DateUtils.formatElapsedTime(it / 1000)) }
                    }
                    edition?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    if (item.started && !item.finished) {
                        val resume = if (anime) {
                            stringResource(
                                TLMR.strings.downloads_watch_position,
                                DateUtils.formatElapsedTime(item.position / 1000),
                            )
                        } else {
                            stringResource(TLMR.strings.downloads_read_position, item.position + 1)
                        }
                        Text(resume, style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                    }
                    if (progress != null) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                            drawStopIndicator = {},
                            gapSize = 0.dp,
                        )
                    }
                }
            }
            val fileRows = buildList {
                add(stringResource(TLMR.strings.downloads_file_name) to (file?.fileName ?: item.name))
                file?.let { add(stringResource(TLMR.strings.downloads_file_size) to downloadSizeText(it.bytes)) }
                file?.let { add(stringResource(TLMR.strings.downloads_file_path) to it.filePath) }
                file?.fileName?.substringAfterLast('.', "")?.takeIf(String::isNotBlank)?.let {
                    add(stringResource(TLMR.strings.downloads_file_format) to it.uppercase())
                }
                modified?.let { add(stringResource(TLMR.strings.downloads_file_modified) to it) }
                edition?.let { add(stringResource(TLMR.strings.downloads_item_release) to it) }
                if (!anime) {
                    pageCount?.let {
                        add(
                            stringResource(TLMR.strings.downloads_page_count) to
                                stringResource(TLMR.strings.downloads_page_count_value, it),
                        )
                    }
                }
            }
            DownloadDetailsSection(stringResource(TLMR.strings.downloads_file_section), fileRows)

            val videoRows = buildList {
                videoMetadata?.let { metadata ->
                    val width = metadata.width
                    val height = metadata.height
                    if (width != null && height != null) {
                        val quality = videoQuality(height)
                        add(
                            stringResource(TLMR.strings.downloads_video_resolution) to
                                stringResource(TLMR.strings.downloads_video_resolution_value, width, height, quality),
                        )
                    }
                    metadata.videoMime?.let {
                        add(stringResource(TLMR.strings.downloads_video_codec) to mediaCodecName(it))
                    }
                    metadata.videoBitrate?.let {
                        add(stringResource(TLMR.strings.downloads_video_bitrate) to formatMediaBitrate(it))
                    }
                    metadata.frameRate?.let {
                        add(stringResource(TLMR.strings.downloads_video_frame_rate) to formatFrameRate(it))
                    }
                    metadata.audioMime?.let {
                        add(stringResource(TLMR.strings.downloads_audio_codec) to mediaCodecName(it))
                    }
                    metadata.audioBitrate?.let {
                        add(stringResource(TLMR.strings.downloads_audio_bitrate) to formatMediaBitrate(it))
                    }
                    metadata.audioSampleRate?.let {
                        add(stringResource(TLMR.strings.downloads_audio_sample_rate) to formatSampleRate(it))
                    }
                    metadata.audioChannels?.let {
                        add(stringResource(TLMR.strings.downloads_audio_channels) to formatAudioChannels(it))
                    }
                    add(stringResource(TLMR.strings.downloads_video_tracks) to metadata.videoTrackCount.toString())
                    add(stringResource(TLMR.strings.downloads_audio_tracks) to metadata.audioTrackCount.toString())
                    add(
                        stringResource(TLMR.strings.downloads_subtitle_tracks) to
                            metadata.subtitleTrackCount.toString(),
                    )
                }
                duration?.let {
                    add(
                        stringResource(TLMR.strings.downloads_item_duration) to
                            DateUtils.formatElapsedTime(it / 1000),
                    )
                }
            }
            if (anime && videoRows.isNotEmpty()) {
                DownloadDetailsSection(stringResource(TLMR.strings.downloads_video_section), videoRows)
            }
        }
    }
}

@Composable
private fun DownloadItemMenu(
    anime: Boolean,
    item: DownloadedItem,
    onDetails: () -> Unit,
    compactArtwork: Boolean,
    enabled: Boolean,
    onOpen: () -> Unit,
    onAlternatePlayer: (Boolean) -> Unit,
    onCast: (() -> Unit)?,
    onToggleFinished: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val progressAction = when {
        anime && item.finished -> AYMR.strings.action_mark_as_unseen
        anime -> AYMR.strings.action_mark_as_seen
        item.finished -> MR.strings.action_mark_as_unread
        else -> MR.strings.action_mark_as_read
    }
    val bookmarkAction = when {
        anime && item.bookmarked -> AYMR.strings.action_remove_bookmark_episode
        anime -> AYMR.strings.action_bookmark_episode
        item.bookmarked -> MR.strings.action_remove_bookmark
        else -> MR.strings.action_bookmark
    }
    Box {
        IconButton(onClick = { expanded = true }, enabled = enabled) {
            Icon(
                Icons.Outlined.MoreVert,
                stringResource(TLMR.strings.downloads_more_actions),
                modifier = Modifier.size(if (compactArtwork) 22.dp else 24.dp),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            val close = { expanded = false }
            DownloadItemAction(
                stringResource(TLMR.strings.downloads_item_details),
                Icons.Outlined.Info,
                close,
                onDetails,
            )
            if (anime) {
                if (onCast != null) {
                    DownloadItemAction(stringResource(TLMR.strings.action_cast), Icons.Outlined.Cast, close, onCast)
                }
                DownloadItemAction(
                    stringResource(AYMR.strings.action_play_internally),
                    Icons.Outlined.PlayArrow,
                    close,
                ) {
                    onAlternatePlayer(false)
                }
                DownloadItemAction(
                    stringResource(AYMR.strings.action_play_externally),
                    Icons.Outlined.PlayArrow,
                    close,
                ) {
                    onAlternatePlayer(true)
                }
            } else {
                DownloadItemAction(stringResource(MR.strings.action_read_now), Icons.Outlined.Book, close, onOpen)
            }
            DownloadItemAction(stringResource(progressAction), Icons.Outlined.Check, close, onToggleFinished)
            DownloadItemAction(stringResource(bookmarkAction), Icons.Outlined.Bookmark, close, onToggleBookmark)
            DownloadItemAction(stringResource(MR.strings.action_delete), Icons.Outlined.Delete, close, onDelete)
        }
    }
}

@Composable
private fun DownloadItemAction(
    label: String,
    icon: ImageVector,
    close: () -> Unit,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = {
            close()
            onClick()
        },
    )
}
