package eu.kanade.tachiyomi.ui.download

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.SearchToolbar
import kotlinx.coroutines.launch
import mihon.core.navigation.DownloadQueueRoute
import mihon.core.navigation.DownloadedTitleRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.LoadingScreen
import java.text.Collator

@Composable
fun DownloadedTitlesScreen(initialAnime: Boolean) {
    val viewModel = metroViewModel<DownloadedTitlesViewModel>()
    val navigator = LocalNavigator.current
    var anime by rememberSaveable { mutableStateOf(initialAnime) }
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    val tabState = rememberSaveableStateHolder()
    val indexing by viewModel.indexing(anime).collectAsStateWithLifecycle()
    var refreshing by remember(anime) { mutableStateOf(false) }
    val refreshScope = rememberCoroutineScope()
    val queued by viewModel.queueSize.collectAsStateWithLifecycle(initialValue = 0)
    val actions = rememberDownloadBatchActions(viewModel, anime)
    var selection by rememberSaveable(anime) { mutableStateOf(LongArray(0)) }
    var visible by remember(anime) { mutableStateOf(emptyList<Long>()) }
    var all by remember(anime) { mutableStateOf(emptyList<DownloadedTitle>()) }
    var overflow by remember { mutableStateOf(false) }
    var deleteTargets by remember { mutableStateOf<List<DownloadedTitle>>(emptyList()) }
    var deletingAll by remember { mutableStateOf(false) }
    val selected = selection.toSet()
    val clear = { selection = LongArray(0) }
    val toggle = { id: Long ->
        selection = if (id in selected) selection.filterNot { it == id }.toLongArray() else selection + id
    }
    BackHandler(selected.isNotEmpty(), clear)
    val selectedIds = selection.toList()
    val selectedMedia = anime
    val resolve = suspend { viewModel.downloadedSelection(selectedMedia, selectedIds) }

    tabState.SaveableStateProvider(anime) {
        val state by viewModel.titles(anime).collectAsStateWithLifecycle()
        val titles = (state as? DownloadsState.Ready)?.data?.titles
        val featured = remember(titles) { titles.orEmpty().sortedByDescending { it.count }.take(5) }
        val showArtwork = featured.isNotEmpty() && query == null
        val gridState = rememberLazyGridState()
        val surface = MaterialTheme.colorScheme.surface
        val toolbarModifier = if (showArtwork) Modifier.downloadArtworkToolbar(gridState, surface) else Modifier
        val tabs: @Composable () -> Unit = {
            DownloadMediaTabs(
                anime = anime,
                enabled = selected.isEmpty() && !actions.busy,
                followsCarousel = showArtwork,
                onSelect = { anime = it },
            )
            if (indexing || refreshing) LinearProgressIndicator(Modifier.fillMaxWidth())
        }

        Scaffold(
            snackbarHost = { SnackbarHost(actions.snackbar) },
            topBar = {
                if (selected.isNotEmpty()) {
                    DownloadSelectionToolbar(
                        count = selected.size,
                        busy = actions.busy,
                        onClear = clear,
                        onSelectAll = visible.takeIf { ids -> ids.any { it !in selected } }?.let { ids ->
                            { selection = (selected + ids).toLongArray() }
                        },
                        onDelete = { deleteTargets = all.filter { it.id in selected } },
                        onCast = if (anime && actions.castEnabled) ({ actions.cast(resolve, clear) }) else null,
                        onPlayback = if (anime) ({ external -> actions.play(external, resolve, clear) }) else null,
                        onFinished = { finished -> actions.finish(anime, finished, resolve, clear) },
                        anime = anime,
                    )
                } else {
                    SearchToolbar(
                        searchQuery = query,
                        modifier = toolbarModifier,
                        backgroundColor = if (showArtwork) Color.Transparent else null,
                        expandedHeight = if (showArtwork) 48.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
                        onChangeSearchQuery = {
                            if ((query == null) != (it == null)) gridState.requestScrollToItem(0)
                            query = it
                        },
                        titleContent = { Text(stringResource(TLMR.strings.downloads_library_title)) },
                        navigateUp = { navigator.pop() },
                        actions = {
                            val queueLabel = stringResource(MR.strings.label_download_queue)
                            val description = if (queued > 0) {
                                stringResource(TLMR.strings.downloads_queue_count, queueLabel, queued)
                            } else {
                                queueLabel
                            }
                            IconButton(
                                onClick = { navigator.push(DownloadQueueRoute) },
                                modifier = Modifier.semantics { contentDescription = description },
                            ) {
                                BadgedBox(badge = {
                                    if (queued > 0) Badge { Text(if (queued > 99) "99+" else queued.toString()) }
                                }) {
                                    Icon(Icons.Outlined.Download, contentDescription = null)
                                }
                            }
                            Box {
                                IconButton(onClick = { overflow = true }) {
                                    Icon(Icons.Outlined.MoreVert, stringResource(TLMR.strings.downloads_more_actions))
                                }
                                DropdownMenu(expanded = overflow, onDismissRequest = { overflow = false }) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(TLMR.strings.downloads_library_refresh)) },
                                        leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null) },
                                        enabled = !indexing && !refreshing,
                                        onClick = {
                                            overflow = false
                                            if (!indexing && !refreshing) {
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
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(MR.strings.action_select_all)) },
                                        enabled = visible.isNotEmpty(),
                                        onClick = {
                                            overflow = false
                                            selection = visible.toLongArray()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(TLMR.strings.downloads_delete_all)) },
                                        enabled = all.isNotEmpty() && !actions.busy,
                                        onClick = {
                                            overflow = false
                                            deletingAll = true
                                            deleteTargets = all
                                        },
                                    )
                                }
                            }
                        },
                    )
                }
            },
        ) { padding ->
            val contentPadding = if (showArtwork) PaddingValues(bottom = padding.calculateBottomPadding()) else padding
            Column(Modifier.fillMaxSize().padding(contentPadding).consumeWindowInsets(contentPadding)) {
                if (!showArtwork) tabs()
                when (val result = state) {
                    DownloadsState.Loading -> LoadingScreen()

                    DownloadsState.Failed -> DownloadsLoadError(viewModel::retry)

                    is DownloadsState.Ready -> DownloadedTitlesGrid(
                        catalog = result.data,
                        gridState = gridState,
                        anime = anime,
                        search = query.orEmpty(),
                        onResetSearch = {
                            if (query != null) gridState.requestScrollToItem(0)
                            query = null
                        },
                        onOpenQueue = { navigator.push(DownloadQueueRoute) },
                        onTitle = { navigator.push(DownloadedTitleRoute(anime, it)) },
                        selected = selected,
                        onToggle = toggle,
                        onCatalog = { titles, filtered ->
                            all = titles
                            visible = filtered
                            val remaining = selection.filter { id -> titles.any { it.id == id } }.toLongArray()
                            if (remaining.size != selection.size) selection = remaining
                        },
                        carousel = if (showArtwork) {
                            {
                                DownloadFeatureCarousel(
                                    titles = featured,
                                    anime = anime,
                                    selected = selected,
                                    onTitle = { id ->
                                        if (selected.isEmpty()) {
                                            navigator.push(
                                                DownloadedTitleRoute(anime, id),
                                            )
                                        } else {
                                            toggle(id)
                                        }
                                    },
                                    onSelect = toggle,
                                )
                            }
                        } else {
                            null
                        },
                        mediaTabs = tabs,
                    )
                }
            }
        }
    }
    if (deleteTargets.isNotEmpty()) {
        val dismiss = {
            deleteTargets = emptyList()
            deletingAll = false
        }
        DeleteDownloadSelectionDialog(
            title = stringResource(
                if (deletingAll) TLMR.strings.downloads_delete_all else TLMR.strings.downloads_delete_selected,
            ),
            summary = deleteTargets.singleOrNull()?.title ?: stringResource(
                TLMR.strings.downloads_delete_titles_summary,
                deleteTargets.size,
                downloadCountText(anime, deleteTargets.sumOf { it.count }),
            ),
            onDismiss = dismiss,
            onDelete = {
                val ids = deleteTargets.map { it.id }
                actions.delete(selectedMedia, { viewModel.downloadedSelection(selectedMedia, ids) }, clear)
                dismiss()
            },
        )
    }
}

@Composable
private fun DownloadMediaTabs(anime: Boolean, enabled: Boolean, followsCarousel: Boolean, onSelect: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val accent = if (followsCarousel) downloadFeatureAccent(anime) else colors.primary
    val background = if (followsCarousel) {
        lerp(downloadFeatureInk(anime), accent, 0.09f)
    } else {
        colors.surfaceContainer
    }
    val inactiveContent = if (followsCarousel) ArtworkForeground.copy(alpha = 0.78f) else colors.onSurfaceVariant
    Column(Modifier.fillMaxWidth().background(background)) {
        HorizontalDivider(color = accent.copy(alpha = 0.16f))
        Row(
            Modifier.fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .selectableGroup(),
        ) {
            listOf(true, false).forEach { isAnime ->
                val active = anime == isAnime
                val foreground = if (active) accent else inactiveContent
                Box(
                    Modifier.weight(1f)
                        .background(if (active) lerp(background, accent, 0.07f) else background)
                        .selectable(active, enabled = enabled, role = Role.Tab) { onSelect(isAnime) }
                        .heightIn(min = 52.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (isAnime) Icons.Outlined.VideoLibrary else Icons.Outlined.Book,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = foreground,
                        )
                        Text(
                            stringResource(if (isAnime) MR.strings.label_anime else MR.strings.label_manga),
                            style = MaterialTheme.typography.labelLarge,
                            color = foreground,
                        )
                    }
                    if (active) {
                        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).background(accent))
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadedTitlesGrid(
    catalog: DownloadCatalog,
    gridState: LazyGridState,
    anime: Boolean,
    search: String,
    onResetSearch: () -> Unit,
    onOpenQueue: () -> Unit,
    onTitle: (Long) -> Unit,
    selected: Set<Long>,
    onToggle: (Long) -> Unit,
    onCatalog: (List<DownloadedTitle>, List<Long>) -> Unit,
    carousel: (@Composable () -> Unit)?,
    mediaTabs: @Composable () -> Unit,
) {
    var membership by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var source by rememberSaveable { mutableStateOf<Long?>(null) }
    var sort by rememberSaveable { mutableStateOf(DownloadSort.Title) }
    var showStorage by rememberSaveable { mutableStateOf(false) }

    val titles = catalog.titles
    val collator = remember { Collator.getInstance() }
    val sources = remember(titles) {
        titles.distinctBy {
            it.sourceId
        }.sortedWith { left, right -> collator.compare(left.sourceName, right.sourceName) }
    }
    val selectedSource = sources.firstOrNull { it.sourceId == source }
    val filtered = remember(titles, membership, selectedSource?.sourceId, sort, search) {
        val titleOrder = Comparator<DownloadedTitle> { left, right -> collator.compare(left.title, right.title) }
        val order = when (sort) {
            DownloadSort.Title -> titleOrder
            DownloadSort.Recent -> compareByDescending(DownloadedTitle::latestModifiedAt).then(titleOrder)
            DownloadSort.Size -> compareByDescending<DownloadedTitle> { it.bytes ?: -1L }.then(titleOrder)
            DownloadSort.Count -> compareByDescending(DownloadedTitle::count).then(titleOrder)
        }
        val query = search.trim()
        titles.filter { title ->
            (membership == null || title.inLibrary == membership) &&
                (selectedSource == null || title.sourceId == selectedSource.sourceId) &&
                (title.title.contains(query, ignoreCase = true) || title.sourceName.contains(query, ignoreCase = true))
        }.sortedWith(order)
    }
    val visibleIds = remember(filtered) { filtered.map { it.id } }
    SideEffect { onCatalog(titles, visibleIds) }
    val open = { id: Long -> if (selected.isEmpty()) onTitle(id) else onToggle(id) }
    val filteredView = search.isNotBlank() || membership != null || selectedSource != null
    val clearFilters = {
        membership = null
        source = null
        sort = DownloadSort.Title
        onResetSearch()
    }
    val itemCount = remember(titles) { titles.sumOf { it.count } }
    val occupied = remember(titles) {
        val byFolder = titles.distinctBy { it.folderUri ?: it.id }
        byFolder.takeIf { folders -> folders.all { it.bytes != null } }?.sumOf { it.bytes ?: 0L }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        state = gridState,
        contentPadding = PaddingValues(top = if (carousel == null) 8.dp else 0.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (carousel != null) {
            item(key = "featured", span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    carousel()
                    mediaTabs()
                }
            }
        }
        if (search.isBlank()) {
            item(key = "storage", span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    DownloadStorageCard(
                        anime = anime,
                        titleCount = titles.size,
                        itemCount = itemCount,
                        occupied = occupied,
                        measuring = catalog.measuring,
                        volume = catalog.volume,
                        onDetails = { showStorage = true },
                    )
                }
            }
        }
        if (titles.isNotEmpty()) {
            item(key = "filters", span = { GridItemSpan(maxLineSpan) }) {
                val count = if (filteredView) {
                    stringResource(TLMR.strings.downloads_showing_titles, filtered.size, titles.size)
                } else {
                    downloadTitleCountText(titles.size)
                }
                DownloadsSectionHeader(
                    title = stringResource(TLMR.strings.downloads_your_library),
                    count = count,
                    onReset = clearFilters.takeIf { filteredView || sort != DownloadSort.Title },
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        .padding(horizontal = 16.dp),
                ) {
                    val membershipLabel = when (membership) {
                        true -> stringResource(TLMR.strings.downloads_in_library)
                        false -> stringResource(TLMR.strings.downloads_outside_library)
                        null -> null
                    }
                    val appliedFilters = listOfNotNull(membershipLabel, selectedSource?.sourceName)
                    DownloadsFilterControl(
                        label = if (appliedFilters.isEmpty()) {
                            stringResource(MR.strings.action_filter)
                        } else {
                            appliedFilters.joinToString(" · ")
                        },
                        active = appliedFilters.isNotEmpty(),
                        icon = Icons.Outlined.FilterList,
                    ) { close ->
                        DownloadsFilterMenuHeading(stringResource(MR.strings.label_library))
                        DownloadsFilterOption(
                            stringResource(TLMR.strings.downloads_all_titles),
                            close,
                            selected = membership == null,
                        ) { membership = null }
                        DownloadsFilterOption(
                            stringResource(TLMR.strings.downloads_in_library),
                            close,
                            selected = membership == true,
                        ) { membership = true }
                        DownloadsFilterOption(
                            stringResource(TLMR.strings.downloads_outside_library),
                            close,
                            selected = membership == false,
                        ) { membership = false }
                        if (sources.size > 1 || selectedSource != null) {
                            HorizontalDivider(Modifier.padding(vertical = 4.dp))
                            DownloadsFilterMenuHeading(stringResource(MR.strings.label_sources))
                            DownloadsFilterOption(
                                stringResource(TLMR.strings.downloads_all_sources),
                                close,
                                selected = selectedSource == null,
                            ) { source = null }
                            sources.forEach { title ->
                                DownloadsFilterOption(
                                    title.sourceName,
                                    close,
                                    selected = selectedSource?.sourceId == title.sourceId,
                                ) { source = title.sourceId }
                            }
                        }
                    }
                    DownloadsFilterControl(
                        label = stringResource(if (sort == DownloadSort.Title) MR.strings.action_sort else sort.label),
                        active = sort != DownloadSort.Title,
                        icon = Icons.AutoMirrored.Outlined.Sort,
                    ) { close ->
                        DownloadSort.entries.forEach { choice ->
                            DownloadsFilterOption(
                                stringResource(choice.label),
                                close,
                                selected = sort == choice,
                            ) { sort = choice }
                        }
                    }
                }
            }
        }
        if (filtered.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Outlined.Download,
                        contentDescription = null,
                        Modifier.size(32.dp),
                        MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        stringResource(
                            if (titles.isEmpty()) TLMR.strings.downloads_library_empty else MR.strings.no_results_found,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (titles.isEmpty()) {
                        TextButton(onClick = onOpenQueue) { Text(stringResource(MR.strings.label_download_queue)) }
                    }
                }
            }
        }
        items(filtered, key = { it.id }, contentType = { "title" }) { title ->
            DownloadedTitleCard(
                title,
                anime,
                selected = title.id in selected,
                onClick = { open(title.id) },
                onLongClick = { onToggle(title.id) },
            )
        }
    }

    if (showStorage) {
        DownloadStorageSheet(
            anime = anime,
            catalog = catalog,
            occupied = occupied,
            onTitle = {
                showStorage = false
                onTitle(it)
            },
            onDismiss = { showStorage = false },
        )
    }
}

private enum class DownloadSort(val label: StringResource) {
    Title(MR.strings.action_sort_alpha),
    Recent(TLMR.strings.downloads_sort_recent),
    Size(TLMR.strings.downloads_sort_size),
    Count(TLMR.strings.downloads_sort_count),
}

@Composable
private fun DownloadedTitleCard(
    title: DownloadedTitle,
    anime: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val selectLabel = stringResource(TLMR.strings.downloads_select)
    Surface(
        shape = MaterialTheme.shapes.large,
        border = if (selected) {
            BorderStroke(
                3.dp,
                MaterialTheme.colorScheme.primary,
            )
        } else {
            null
        },
        modifier = Modifier.padding(horizontal = 8.dp),
    ) {
        DownloadArtwork(
            cover = title.cover,
            anime = anime,
            modifier = Modifier.fillMaxWidth().aspectRatio(0.68f)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick, onLongClickLabel = selectLabel)
                .semantics { this.selected = selected },
        ) {
            if (selected) {
                Icon(
                    Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape).padding(4.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            title.bytes?.let { bytes ->
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(9.dp),
                    color = Color(0xE9131724),
                    contentColor = ArtworkForeground,
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(
                        downloadSizeText(bytes),
                        Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Column(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    title.title,
                    color = ArtworkForeground,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    downloadCountText(anime, title.count),
                    color = ArtworkForeground,
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    title.sourceName,
                    color = ArtworkForeground.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!title.inLibrary) {
                    Text(
                        stringResource(TLMR.strings.downloads_outside_library),
                        style = MaterialTheme.typography.labelSmall,
                        color = ArtworkForeground.copy(alpha = 0.82f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun DownloadCover(cover: Any, modifier: Modifier = Modifier) {
    Box(
        modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.Image, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        AsyncImage(
            model = cover,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DownloadsSectionHeader(
    title: String,
    count: String,
    onReset: (() -> Unit)?,
    modifier: Modifier = Modifier,
    controlsPerRow: Int = 2,
    controls: @Composable FlowRowScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    title,
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(count, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            if (onReset != null) {
                TextButton(onClick = onReset) { Text(stringResource(TLMR.strings.downloads_clear_filters)) }
            }
        }
        BoxWithConstraints(Modifier.widthIn(max = 540.dp).fillMaxWidth()) {
            val minimumWidth = if (controlsPerRow == 3) 102.dp else 140.dp
            val columns = (maxWidth / (minimumWidth * LocalDensity.current.fontScale))
                .toInt().coerceIn(1, controlsPerRow)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = colors.surfaceContainer,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.28f)),
            ) {
                Box(
                    Modifier.background(
                        Brush.horizontalGradient(
                            listOf(colors.primary.copy(alpha = 0.07f), colors.tertiary.copy(alpha = 0.1f)),
                        ),
                    ),
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        maxItemsInEachRow = columns,
                        content = controls,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FlowRowScope.DownloadsFilterControl(
    label: String,
    active: Boolean,
    icon: ImageVector,
    compact: Boolean = false,
    options: @Composable (() -> Unit) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Box(Modifier.weight(1f).fillMaxRowHeight(), propagateMinConstraints = true) {
        val shape = MaterialTheme.shapes.medium
        Box(
            Modifier.matchParentSize().background(
                brush = if (active) {
                    Brush.horizontalGradient(listOf(colors.primary, colors.tertiary))
                } else {
                    Brush.horizontalGradient(
                        listOf(
                            colors.surfaceContainerHigh.copy(alpha = 0.72f),
                            colors.surfaceContainerHigh.copy(alpha = 0.48f),
                        ),
                    )
                },
                shape = shape,
            ),
        )
        Surface(
            onClick = { expanded = true },
            color = Color.Transparent,
            contentColor = if (active) colors.onPrimary else colors.onSurface,
            shape = shape,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(if (compact) 16.dp else 18.dp))
                Text(
                    label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    Icons.Outlined.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(if (compact) 14.dp else 18.dp),
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) { options { expanded = false } }
    }
}

@Composable
private fun DownloadsFilterMenuHeading(text: String) {
    Text(
        text,
        Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun DownloadsFilterOption(
    label: String,
    close: () -> Unit,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(label) },
        modifier = if (selected) Modifier.semantics { this.selected = true } else Modifier,
        trailingIcon = if (selected) ({ Icon(Icons.Outlined.Check, contentDescription = null) }) else null,
        onClick = {
            onClick()
            close()
        },
    )
}

@Composable
internal fun DownloadsLoadError(retry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(TLMR.strings.downloads_load_error))
        TextButton(onClick = retry) { Text(stringResource(MR.strings.action_retry)) }
    }
}

@Composable
internal fun downloadSizeText(bytes: Long?): String =
    if (bytes != null) {
        Formatter.formatFileSize(LocalContext.current, bytes)
    } else {
        stringResource(TLMR.strings.downloads_size_unavailable)
    }

@Composable
internal fun downloadCountText(anime: Boolean, count: Int): String =
    pluralStringResource(
        if (anime) TLMR.plurals.downloads_episode_count else TLMR.plurals.downloads_chapter_count,
        count,
        count,
    )

@Composable
internal fun downloadTitleCountText(
    count: Int,
): String = pluralStringResource(TLMR.plurals.downloads_title_count, count, count)
