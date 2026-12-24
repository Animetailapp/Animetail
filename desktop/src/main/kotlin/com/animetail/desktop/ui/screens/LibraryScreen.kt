package com.animetail.desktop.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FlipToFront
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveDone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.CategoryDisplayOverride
import com.animetail.desktop.core.LibraryDisplayMode
import com.animetail.desktop.core.LibraryGroupMode
import com.animetail.desktop.core.LibrarySortMode
import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.LibrarySearchEngine
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.extensions.SmartUpdateSchedule
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.pluralRes
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.i18n.tr
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.BadgeBox
import com.animetail.desktop.ui.components.BadgeGroup
import com.animetail.desktop.ui.components.BadgeIconBox
import com.animetail.desktop.ui.components.CountPill
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.EmptyState
import com.animetail.desktop.ui.components.ItemCoverBook
import com.animetail.desktop.ui.components.SearchTopAppBar
import com.animetail.desktop.ui.theme.active
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class TriState {
    OFF,
    INCLUDE,
    EXCLUDE,
    ;

    fun next(): TriState = when (this) {
        OFF -> INCLUDE
        INCLUDE -> EXCLUDE
        EXCLUDE -> OFF
    }
}

private data class LibraryFilterState(
    val downloaded: TriState = TriState.OFF,
    val unread: TriState = TriState.OFF,
    val started: TriState = TriState.OFF,
    val bookmarked: TriState = TriState.OFF,
    val completed: TriState = TriState.OFF,
    val intervalCustom: TriState = TriState.OFF,
    val tracked: TriState = TriState.OFF,
    val perTracker: Map<Long, TriState> = emptyMap(),
) {
    val activeCount: Int
        get() = listOf(downloaded, unread, started, bookmarked, completed, intervalCustom, tracked)
            .count { it != TriState.OFF } + perTracker.values.count { it != TriState.OFF }
}

private data class LibraryGroup(
    val key: String,
    val label: String,
    val entries: List<MediaEntry>,
)

/** Resolved display/sort settings for the active library category (falling back to global defaults). */
data class EffectiveCategoryDisplay(
    val displayMode: LibraryDisplayMode,
    val sortMode: LibrarySortMode,
    val sortAsc: Boolean,
    val columns: Int,
    val hasOverride: Boolean = false,
)

fun resolveCategoryDisplay(
    settings: AppSettings,
    categoryId: Long?,
): EffectiveCategoryDisplay {
    val override = if (categoryId != null) settings.categorizedDisplaySettings[categoryId] else null
    return EffectiveCategoryDisplay(
        displayMode = override?.displayMode ?: settings.libraryDisplayMode,
        sortMode = override?.sortMode ?: settings.librarySortMode,
        sortAsc = override?.sortAsc ?: settings.librarySortAsc,
        columns = override?.columns ?: settings.libraryColumns,
        hasOverride = override != null,
    )
}

private fun matchesTriState(state: TriState, value: Boolean): Boolean = when (state) {
    TriState.OFF -> true
    TriState.INCLUDE -> value
    TriState.EXCLUDE -> !value
}

@Composable
fun LibraryScreen(appState: DesktopAppState, mediaType: MediaType = MediaType.ANIME) {
    val strings = LocalStrings.current
    val dbVersion by appState.db.changes.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    val updateProgress by appState.libraryUpdater.progress.collectAsState()
    val sources by appState.extensionManager.sources.collectAsState()

    var activeType by remember(mediaType) { mutableStateOf(mediaType) }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var filters by remember { mutableStateOf(LibraryFilterState()) }
    var randomSeed by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var showHiddenCategories by remember(settings.showHiddenCategories) {
        mutableStateOf(settings.showHiddenCategories)
    }
    var showPinPromptForHidden by remember { mutableStateOf(false) }
    var titleTapCount by remember { mutableIntStateOf(0) }
    var lastTitleTapMs by remember { mutableLongStateOf(0L) }

    var showSettingsDialog by remember { mutableStateOf(false) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }

    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showBulkCategoriesDialog by remember { mutableStateOf(false) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var showDownloadMenu by remember { mutableStateOf(false) }

    LaunchedEffect(mediaType) {
        selectedCategoryId = null
        selectionMode = false
        selectedIds = emptySet()
    }

    val allCategories = remember(dbVersion, activeType) { appState.db.getCategories(activeType) }
    val hiddenCategoryIds = remember(allCategories) {
        allCategories.filter { it.hidden }.mapTo(hashSetOf()) { it.id }
    }
    val visibleCategories = remember(allCategories, showHiddenCategories) {
        if (showHiddenCategories) allCategories else allCategories.filterNot { it.hidden }
    }

    LaunchedEffect(showHiddenCategories, selectedCategoryId, hiddenCategoryIds) {
        if (!showHiddenCategories && selectedCategoryId != null && selectedCategoryId in hiddenCategoryIds) {
            selectedCategoryId = null
        }
    }

    val allEntries = remember(dbVersion, activeType) { appState.db.getLibraryEntries(activeType) }
    val visibleEntries = remember(allEntries, showHiddenCategories, hiddenCategoryIds) {
        if (showHiddenCategories || hiddenCategoryIds.isEmpty()) {
            allEntries
        } else {
            allEntries.filter { entry ->
                entry.categoryIds.isEmpty() || entry.categoryIds.any { it !in hiddenCategoryIds }
            }
        }
    }

    val downloadedCounts = remember(dbVersion, activeType) {
        appState.downloadManager.getDownloadedTitles()
            .filter { it.entry.mediaType == activeType }
            .associate { it.entry.id to it.downloadedCount }
    }

    val tracksByEntry = remember(dbVersion, allEntries) {
        allEntries.associate { it.id to appState.db.getTracks(it.id) }
    }

    val availableTrackers = remember(tracksByEntry) {
        tracksByEntry.values.flatten()
            .map { it.trackerId }
            .distinct()
            .sorted()
            .map { tid -> tid to (appState.trackerManager.trackerById(tid)?.name ?: "#$tid") }
    }

    val airingTimes = remember(dbVersion, activeType) {
        runCatching { appState.db.getAllAiringTimes() }.getOrDefault(emptyMap())
    }

    val latestFetchDates = remember(dbVersion, activeType) {
        runCatching { appState.db.getLatestFetchDates(activeType) }.getOrDefault(emptyMap())
    }

    val sourceLangMap = remember(sources, activeType) {
        sources.filter { it.mediaType == activeType }.associate { it.id to it.lang }
    }

    val effectiveDisplay = remember(
        selectedCategoryId,
        settings.categorizedDisplaySettings,
        settings.libraryDisplayMode,
        settings.librarySortMode,
        settings.librarySortAsc,
        settings.libraryColumns,
    ) {
        resolveCategoryDisplay(settings, selectedCategoryId)
    }

    val filtered = remember(
        visibleEntries,
        selectedCategoryId,
        searchQuery,
        filters,
        settings.downloadedOnly,
        downloadedCounts,
        tracksByEntry,
        airingTimes,
        latestFetchDates,
        effectiveDisplay,
        settings.libraryGroupMode,
        randomSeed,
    ) {
        val nowMillis = System.currentTimeMillis()
        val byCat = if (settings.libraryGroupMode == LibraryGroupMode.DEFAULT && selectedCategoryId != null) {
            visibleEntries.filter { selectedCategoryId in it.categoryIds }
        } else {
            visibleEntries
        }
        val bySearch = LibrarySearchEngine.filter(byCat, searchQuery) { appState.resolveEntrySourceName(it) }
        val effectiveDownloaded = if (settings.downloadedOnly) TriState.INCLUDE else filters.downloaded
        val byTri = bySearch.filter { entry ->
            val isDownloaded = (downloadedCounts[entry.id] ?: 0) > 0
            val hasUnread = entry.unreadOrUnseenCount > 0
            val isCompleted = entry.status == MediaStatus.COMPLETED ||
                (entry.totalCount > 0 && entry.unreadOrUnseenCount == 0)
            val entryTracks = tracksByEntry[entry.id].orEmpty()
            val isTracked = entryTracks.isNotEmpty()
            val airingMillis = SmartUpdateSchedule.normalizeEpochMillis(airingTimes[entry.id]?.nextAiringTime ?: 0L)
            val isAiringOrInterval = entry.status == MediaStatus.ONGOING ||
                entry.status == MediaStatus.UPCOMING ||
                airingMillis > nowMillis
            val matchesPerTracker = filters.perTracker.all { (trackerId, state) ->
                matchesTriState(state, entryTracks.any { it.trackerId == trackerId })
            }
            matchesTriState(effectiveDownloaded, isDownloaded) &&
                matchesTriState(filters.unread, hasUnread) &&
                matchesTriState(filters.started, entry.started) &&
                matchesTriState(filters.bookmarked, entry.hasBookmarked) &&
                matchesTriState(filters.completed, isCompleted) &&
                matchesTriState(filters.intervalCustom, isAiringOrInterval) &&
                matchesTriState(filters.tracked, isTracked) &&
                matchesPerTracker
        }
        sortEntries(
            entries = byTri,
            sortMode = effectiveDisplay.sortMode,
            asc = effectiveDisplay.sortAsc,
            tracksByEntry = tracksByEntry,
            latestFetchDates = latestFetchDates,
            airingTimes = airingTimes.mapValues { SmartUpdateSchedule.normalizeEpochMillis(it.value.nextAiringTime) },
            randomSeed = randomSeed,
        )
    }

    val groups = remember(
        filtered,
        settings.libraryGroupMode,
        visibleCategories,
        tracksByEntry,
        strings,
    ) {
        buildGroups(
            entries = filtered,
            groupMode = settings.libraryGroupMode,
            categories = visibleCategories,
            tracksByEntry = tracksByEntry,
            appState = appState,
            strings = strings,
        )
    }

    val exitSelection: () -> Unit = {
        selectionMode = false
        selectedIds = emptySet()
    }

    val toggleSelected: (Long) -> Unit = { id ->
        val next = if (id in selectedIds) selectedIds - id else selectedIds + id
        selectedIds = next
        if (next.isEmpty()) selectionMode = false
    }

    val onContinueEntry: (MediaEntry) -> Unit = { entry ->
        if (entry.mediaType == MediaType.ANIME) {
            val eps = appState.db.getEpisodes(entry.id)
            val target = eps.sortedWith(compareBy({ it.episodeNumber }, { it.sourceOrder }))
                .firstOrNull { !it.seen }
                ?: eps.firstOrNull()
            if (target != null) {
                appState.openPlayer(entry, target, eps)
            } else {
                appState.push(DesktopRoute.Detail(entry))
            }
        } else {
            val chs = appState.db.getChapters(entry.id)
            val target = chs.sortedWith(compareBy({ it.chapterNumber }, { it.sourceOrder }))
                .firstOrNull { !it.read }
                ?: chs.firstOrNull()
            if (target != null) {
                appState.push(DesktopRoute.Reader(entry, target, chs))
            } else {
                appState.push(DesktopRoute.Detail(entry))
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SearchTopAppBar(
            title = if (activeType == MediaType.ANIME) {
                stringRes("label_anime", "Anime")
            } else {
                stringRes("label_manga", "Manga")
            },
            countBadge = filtered.size,
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            searchPlaceholder = "${stringRes("action_search", "Search")}…",
            actionModeCount = if (selectionMode) selectedIds.size else 0,
            onCancelActionMode = exitSelection,
            actionModeActions = {
                IconButton(onClick = { selectedIds = filtered.mapTo(hashSetOf()) { it.id } }) {
                    Icon(Icons.Default.SelectAll, contentDescription = stringRes("action_select_all", "Select all"))
                }
                IconButton(
                    onClick = {
                        val allIds = filtered.mapTo(hashSetOf()) { it.id }
                        val inverted = allIds - selectedIds
                        selectedIds = inverted
                        if (inverted.isEmpty()) selectionMode = false
                    },
                ) {
                    Icon(
                        Icons.Default.FlipToFront,
                        contentDescription = stringRes("action_select_inverse", "Select inverse"),
                    )
                }
            },
            actions = {
                IconButton(onClick = { showSettingsDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = stringRes("action_filter", "Filter"),
                        tint = if (filters.activeCount > 0) {
                            MaterialTheme.colorScheme.active
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
                Box {
                    IconButton(onClick = { showOverflowMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = stringRes("action_menu", "Menu"))
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false },
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (updateProgress.isRunning) {
                                        stringRes("action_cancel", "Cancel")
                                    } else {
                                        stringRes("action_update_library", "Update library")
                                    },
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    if (updateProgress.isRunning) Icons.Default.Stop else Icons.Default.Refresh,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                showOverflowMenu = false
                                if (updateProgress.isRunning) {
                                    appState.libraryUpdater.stop()
                                } else {
                                    val catId = selectedCategoryId
                                    if (catId != null) {
                                        appState.libraryUpdater.startCategoryUpdate(activeType, catId)
                                    } else {
                                        appState.libraryUpdater.startGlobalUpdate(activeType)
                                    }
                                }
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringRes("action_open_random_manga", "Open random entry")) },
                            leadingIcon = { Icon(Icons.Default.Shuffle, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                val pool = filtered.ifEmpty { visibleEntries }
                                val picked = pool.randomOrNull()
                                if (picked != null) {
                                    appState.push(DesktopRoute.Detail(picked))
                                } else {
                                    appState.showMessage(strings.getOrDefault("no_results_found", "No results found"))
                                }
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringRes("action_select_all", "Select")) },
                            leadingIcon = { Icon(Icons.Default.Checklist, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                selectionMode = true
                                selectedIds = emptySet()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringRes("action_add_category", "Add category")) },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                showNewCategoryDialog = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringRes("action_edit_categories", "Edit categories")) },
                            leadingIcon = {
                                Icon(Icons.AutoMirrored.Filled.Label, contentDescription = null)
                            },
                            onClick = {
                                showOverflowMenu = false
                                appState.push(DesktopRoute.CategoriesManager)
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (showHiddenCategories) {
                                        stringRes("desktop_hide_categories", "Hide hidden categories")
                                    } else {
                                        stringRes("desktop_show_categories", "Show hidden categories")
                                    },
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    if (showHiddenCategories) Icons.Default.LockOpen else Icons.Default.Lock,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                showOverflowMenu = false
                                if (!showHiddenCategories &&
                                    settings.secretCategoriesRequireAuth &&
                                    settings.appLockEnabled &&
                                    settings.appLockPinHash.isNotBlank()
                                ) {
                                    showPinPromptForHidden = true
                                } else {
                                    showHiddenCategories = !showHiddenCategories
                                }
                            },
                        )
                    }
                }
            },
        )

        if (settings.showCategoryTabs &&
            settings.libraryGroupMode == LibraryGroupMode.DEFAULT &&
            visibleCategories.isNotEmpty()
        ) {
            val selectedTabIndex = if (selectedCategoryId == null) {
                0
            } else {
                val idx = visibleCategories.indexOfFirst { it.id == selectedCategoryId }
                if (idx >= 0) idx + 1 else 0
            }
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                edgePadding = 0.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Tab(
                    selected = selectedCategoryId == null,
                    onClick = { selectedCategoryId = null },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(stringRes("all", "All"), maxLines = 1)
                            if (settings.showCategoryCounts) {
                                CountPill(text = visibleEntries.size.toString(), fontSize = 10.sp)
                            }
                        }
                    },
                )
                visibleCategories.forEach { cat ->
                    val count = visibleEntries.count { cat.id in it.categoryIds }
                    Tab(
                        selected = selectedCategoryId == cat.id,
                        onClick = {
                            selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id
                        },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (cat.hidden) {
                                    Icon(
                                        Icons.Default.Lock,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                                Text(cat.name, maxLines = 1)
                                if (settings.showCategoryCounts) {
                                    CountPill(text = count.toString(), fontSize = 10.sp)
                                }
                            }
                        },
                    )
                }
            }
        }

        if (searchQuery.isNotBlank()) {
            val trimmedQuery = searchQuery.trim()
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        appState.push(DesktopRoute.Browse(initialQuery = trimmedQuery, initialTab = 2))
                    },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = tr("desktop_search_globally", trimmedQuery),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    CountPill(text = "${filtered.size}", fontSize = 11.sp)
                }
            }
        }

        val markEntryAllSeen: (MediaEntry, Boolean) -> Unit = { entry, completed ->
            if (entry.mediaType == MediaType.ANIME) {
                appState.db.getEpisodes(entry.id).forEach { ep ->
                    if (ep.seen != completed) appState.db.setEpisodeSeen(ep.id, completed)
                }
            } else {
                appState.db.getChapters(entry.id).forEach { ch ->
                    if (ch.read != completed) appState.db.setChapterRead(ch.id, completed)
                }
            }
            val statusKey = when {
                entry.mediaType == MediaType.ANIME && completed -> "action_mark_as_seen"
                entry.mediaType == MediaType.ANIME -> "action_mark_as_unseen"
                completed -> "action_mark_as_read"
                else -> "action_mark_as_unread"
            }
            appState.showMessage("${entry.effectiveTitle} · ${strings.getOrDefault(statusKey, "Updated")}")
        }

        val downloadNextForEntry: (MediaEntry, Int) -> Unit = { entry, limit ->
            if (entry.mediaType == MediaType.ANIME) {
                val next = appState.db.getEpisodes(entry.id)
                    .sortedBy { it.episodeNumber }
                    .filter { !it.seen }
                    .take(limit)
                if (next.isNotEmpty()) {
                    appState.downloadManager.enqueueEpisodes(entry, next)
                    appState.showMessage(strings.getOrDefault("download_summary_queued", "%d queued", next.size))
                } else {
                    appState.showMessage(strings.getOrDefault("no_results_found", "No results found"))
                }
            } else {
                val next = appState.db.getChapters(entry.id)
                    .sortedBy { it.chapterNumber }
                    .filter { !it.read }
                    .take(limit)
                if (next.isNotEmpty()) {
                    appState.downloadManager.enqueueChapters(entry, next)
                    appState.showMessage(strings.getOrDefault("download_summary_queued", "%d queued", next.size))
                } else {
                    appState.showMessage(strings.getOrDefault("no_results_found", "No results found"))
                }
            }
        }

        if (updateProgress.isRunning && settings.libraryProgressBanner) {
            LibraryUpdateBanner(
                progress = updateProgress,
                style = settings.libraryProgressBannerStyle,
                notifySkipped = settings.notifySkippedUpdates,
                onStop = { appState.libraryUpdater.stop() },
            )
        } else if (settings.libraryUpdateShowTabBadge && updateProgress.newItemsCount > 0) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable { appState.navigateRoot(DesktopRoute.Updates) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringRes("label_recent_updates", "Updates"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold,
                    )
                    CountPill(text = "+${updateProgress.newItemsCount}", fontSize = 10.sp)
                }
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            if (filtered.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.CollectionsBookmark,
                    title = if (searchQuery.isNotBlank() || filters.activeCount > 0) {
                        stringRes("no_results_found", "No results found")
                    } else {
                        stringRes("information_empty_library", "Your library is empty")
                    },
                    action = {
                        if (searchQuery.isNotBlank()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        appState.push(
                                            DesktopRoute.Browse(initialQuery = searchQuery.trim(), initialTab = 2),
                                        )
                                    },
                                ) {
                                    Icon(
                                        Icons.Default.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr("desktop_search_globally", searchQuery.trim()))
                                }
                                OutlinedButton(
                                    onClick = {
                                        searchQuery = ""
                                        filters = LibraryFilterState()
                                    },
                                ) { Text(stringRes("action_reset", "Reset")) }
                            }
                        } else if (filters.activeCount > 0) {
                            OutlinedButton(
                                onClick = {
                                    searchQuery = ""
                                    filters = LibraryFilterState()
                                },
                            ) { Text(stringRes("action_reset", "Reset")) }
                        } else {
                            Button(onClick = { appState.navigateRoot(DesktopRoute.Browse()) }) {
                                Text(stringRes("action_global_search", "Browse"))
                            }
                        }
                    },
                )
            } else if (effectiveDisplay.displayMode == LibraryDisplayMode.LIST) {
                val showHeaders = settings.libraryGroupMode != LibraryGroupMode.DEFAULT &&
                    settings.libraryGroupMode != LibraryGroupMode.UNGROUPED
                val listState = rememberLazyListState()
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        groups.forEach { group ->
                            if (showHeaders) {
                                item(key = "hdr_${group.key}") {
                                    LibraryGroupHeader(label = group.label, count = group.entries.size)
                                }
                            }
                            items(group.entries, key = { "${group.key}_${it.id}" }) { entry ->
                                LibraryListRow(
                                    entry = entry,
                                    sourceName = appState.resolveEntrySourceName(entry),
                                    sourceLang = sourceLangMap[entry.sourceId].orEmpty(),
                                    downloadedCount = downloadedCounts[entry.id] ?: 0,
                                    nextAiringMillis = SmartUpdateSchedule.normalizeEpochMillis(
                                        airingTimes[entry.id]?.nextAiringTime ?: 0L,
                                    ),
                                    settings = settings,
                                    selectionMode = selectionMode,
                                    isSelected = entry.id in selectedIds,
                                    onClick = {
                                        if (selectionMode) {
                                            toggleSelected(entry.id)
                                        } else {
                                            appState.push(DesktopRoute.Detail(entry))
                                        }
                                    },
                                    onLongClick = {
                                        selectionMode = true
                                        selectedIds = selectedIds + entry.id
                                    },
                                    onContinue = { onContinueEntry(entry) },
                                    onOpenCategories = {
                                        selectedIds = setOf(entry.id)
                                        showBulkCategoriesDialog = true
                                    },
                                    onMarkAllSeen = { markEntryAllSeen(entry, true) },
                                    onMarkAllUnseen = { markEntryAllSeen(entry, false) },
                                    onDownloadNext5 = { downloadNextForEntry(entry, 5) },
                                    onMigrate = { appState.push(DesktopRoute.Migration(entry)) },
                                    onRemoveFromLibrary = {
                                        selectedIds = setOf(entry.id)
                                        showBulkDeleteConfirm = true
                                    },
                                )
                            }
                        }
                    }
                    DesktopVerticalScrollbar(listState)
                }
            } else {
                val columns = if (effectiveDisplay.columns > 0) {
                    GridCells.Fixed(effectiveDisplay.columns.coerceIn(1, 10))
                } else {
                    GridCells.Adaptive(128.dp)
                }
                val showHeaders = settings.libraryGroupMode != LibraryGroupMode.DEFAULT &&
                    settings.libraryGroupMode != LibraryGroupMode.UNGROUPED
                val gridState = rememberLazyGridState()
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = columns,
                        contentPadding = PaddingValues(start = 8.dp, top = 8.dp, end = 14.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        groups.forEach { group ->
                            if (showHeaders) {
                                item(
                                    key = "hdr_${group.key}",
                                    span = { GridItemSpan(maxLineSpan) },
                                ) {
                                    LibraryGroupHeader(label = group.label, count = group.entries.size)
                                }
                            }
                            items(group.entries, key = { "${group.key}_${it.id}" }) { entry ->
                                LibraryGridCard(
                                    entry = entry,
                                    sourceName = appState.resolveEntrySourceName(entry),
                                    sourceLang = sourceLangMap[entry.sourceId].orEmpty(),
                                    downloadedCount = downloadedCounts[entry.id] ?: 0,
                                    nextAiringMillis = SmartUpdateSchedule.normalizeEpochMillis(
                                        airingTimes[entry.id]?.nextAiringTime ?: 0L,
                                    ),
                                    displayMode = effectiveDisplay.displayMode,
                                    settings = settings,
                                    selectionMode = selectionMode,
                                    isSelected = entry.id in selectedIds,
                                    onClick = {
                                        if (selectionMode) {
                                            toggleSelected(entry.id)
                                        } else {
                                            appState.push(DesktopRoute.Detail(entry))
                                        }
                                    },
                                    onLongClick = {
                                        selectionMode = true
                                        selectedIds = selectedIds + entry.id
                                    },
                                    onContinue = { onContinueEntry(entry) },
                                    onOpenCategories = {
                                        selectedIds = setOf(entry.id)
                                        showBulkCategoriesDialog = true
                                    },
                                    onMarkAllSeen = { markEntryAllSeen(entry, true) },
                                    onMarkAllUnseen = { markEntryAllSeen(entry, false) },
                                    onDownloadNext5 = { downloadNextForEntry(entry, 5) },
                                    onMigrate = { appState.push(DesktopRoute.Migration(entry)) },
                                    onRemoveFromLibrary = {
                                        selectedIds = setOf(entry.id)
                                        showBulkDeleteConfirm = true
                                    },
                                )
                            }
                        }
                    }
                    DesktopVerticalScrollbar(gridState)
                }
            }
        }

        AnimatedVisibility(visible = selectionMode && selectedIds.isNotEmpty()) {
            val selectedEntries = remember(selectedIds, allEntries) {
                allEntries.filter { it.id in selectedIds }
            }
            Surface(
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                color = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                tonalElevation = 3.dp,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BulkActionButton(
                        icon = Icons.AutoMirrored.Filled.Label,
                        label = stringRes("categories", "Categories"),
                        onClick = { showBulkCategoriesDialog = true },
                    )
                    BulkActionButton(
                        icon = Icons.Default.DoneAll,
                        label = if (activeType == MediaType.ANIME) {
                            stringRes("action_mark_as_seen", "Watched")
                        } else {
                            stringRes("action_mark_as_read", "Read")
                        },
                        onClick = {
                            selectedEntries.forEach { entry ->
                                if (entry.mediaType == MediaType.ANIME) {
                                    appState.db.getEpisodes(entry.id).forEach { ep ->
                                        if (!ep.seen) appState.db.setEpisodeSeen(ep.id, true)
                                    }
                                } else {
                                    appState.db.getChapters(entry.id).forEach { ch ->
                                        if (!ch.read) appState.db.setChapterRead(ch.id, true)
                                    }
                                }
                            }
                            val okLabel = strings.getOrDefault("action_ok", "Done")
                            appState.showMessage("${selectedEntries.size} · $okLabel")
                            exitSelection()
                        },
                    )
                    BulkActionButton(
                        icon = Icons.Default.RemoveDone,
                        label = if (activeType == MediaType.ANIME) {
                            stringRes("action_mark_as_unseen", "Unwatched")
                        } else {
                            stringRes("action_mark_as_unread", "Unread")
                        },
                        onClick = {
                            selectedEntries.forEach { entry ->
                                if (entry.mediaType == MediaType.ANIME) {
                                    appState.db.getEpisodes(entry.id).forEach { ep ->
                                        if (ep.seen) appState.db.setEpisodeSeen(ep.id, false)
                                    }
                                } else {
                                    appState.db.getChapters(entry.id).forEach { ch ->
                                        if (ch.read) appState.db.setChapterRead(ch.id, false)
                                    }
                                }
                            }
                            val okLabel = strings.getOrDefault("action_ok", "Done")
                            appState.showMessage("${selectedEntries.size} · $okLabel")
                            exitSelection()
                        },
                    )
                    Box {
                        BulkActionButton(
                            icon = Icons.Default.Download,
                            label = stringRes("action_download", "Download"),
                            onClick = { showDownloadMenu = true },
                        )
                        DropdownMenu(
                            expanded = showDownloadMenu,
                            onDismissRequest = { showDownloadMenu = false },
                        ) {
                            val dlAmountKey = if (activeType == MediaType.ANIME) {
                                "download_amount_anime"
                            } else {
                                "download_amount"
                            }
                            val unreadKey = if (activeType == MediaType.ANIME) {
                                "download_unseen"
                            } else {
                                "download_unread"
                            }
                            listOf(
                                1 to pluralRes(dlAmountKey, 1, 1),
                                5 to pluralRes(dlAmountKey, 5, 5),
                                Int.MAX_VALUE to stringRes(unreadKey, "Unread"),
                            ).forEach { (limit, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        showDownloadMenu = false
                                        var queued = 0
                                        selectedEntries.forEach { entry ->
                                            if (entry.mediaType == MediaType.ANIME) {
                                                val next = appState.db.getEpisodes(entry.id)
                                                    .sortedBy { it.episodeNumber }
                                                    .filter { !it.seen }
                                                    .take(limit)
                                                if (next.isNotEmpty()) {
                                                    appState.downloadManager.enqueueEpisodes(entry, next)
                                                    queued += next.size
                                                }
                                            } else {
                                                val next = appState.db.getChapters(entry.id)
                                                    .sortedBy { it.chapterNumber }
                                                    .filter { !it.read }
                                                    .take(limit)
                                                if (next.isNotEmpty()) {
                                                    appState.downloadManager.enqueueChapters(entry, next)
                                                    queued += next.size
                                                }
                                            }
                                        }
                                        appState.showMessage(
                                            strings.getOrDefault("download_summary_queued", "%d queued", queued),
                                        )
                                        exitSelection()
                                    },
                                )
                            }
                        }
                    }
                    if (selectedEntries.size == 1) {
                        BulkActionButton(
                            icon = Icons.Default.SwapHoriz,
                            label = stringRes("action_migrate", "Migrate"),
                            onClick = {
                                val target = selectedEntries.first()
                                exitSelection()
                                appState.push(DesktopRoute.Migration(target))
                            },
                        )
                    }
                    BulkActionButton(
                        icon = Icons.Default.Delete,
                        label = stringRes("action_delete", "Delete"),
                        tint = MaterialTheme.colorScheme.error,
                        onClick = { showBulkDeleteConfirm = true },
                    )
                }
            }
        }
    }

    if (showPinPromptForHidden) {
        var pinInput by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showPinPromptForHidden = false },
            title = { Text(stringRes("secret_categories_unlock_title", "Show secret categories")) },
            text = {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        pinInput = it
                        pinError = false
                    },
                    label = { Text(stringRes("desktop_pin_code", "PIN")) },
                    singleLine = true,
                    isError = pinError,
                    supportingText = if (pinError) {
                        { Text(stringRes("download_error", "Error")) }
                    } else {
                        null
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            dismissButton = {
                TextButton(onClick = { showPinPromptForHidden = false }) {
                    Text(stringRes("action_cancel", "Cancel"))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (DesktopAppState.hashPin(pinInput) == settings.appLockPinHash) {
                            showHiddenCategories = true
                            showPinPromptForHidden = false
                        } else {
                            pinError = true
                        }
                    },
                ) { Text(stringRes("action_ok", "OK")) }
            },
        )
    }

    if (showSettingsDialog) {
        val activeCategoryName = selectedCategoryId?.let { id ->
            allCategories.firstOrNull { it.id == id }?.name
        }
        LibrarySettingsDialog(
            mediaType = activeType,
            selectedCategoryId = selectedCategoryId,
            selectedCategoryName = activeCategoryName,
            effectiveDisplay = effectiveDisplay,
            filters = filters,
            availableTrackers = availableTrackers,
            onFiltersChange = { filters = it },
            settings = settings,
            onUpdateSettings = { transform ->
                val prevSort = effectiveDisplay.sortMode
                val next = appState.settingsStore.update(transform)
                val nextSort = resolveCategoryDisplay(next, selectedCategoryId).sortMode
                if (nextSort == LibrarySortMode.RANDOM && prevSort != LibrarySortMode.RANDOM) {
                    randomSeed = System.currentTimeMillis()
                }
            },
            onDismiss = { showSettingsDialog = false },
        )
    }

    if (showNewCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showNewCategoryDialog = false },
            title = { Text(stringRes("action_add_category", "Add category")) },
            text = {
                OutlinedTextField(
                    value = newCategoryName,
                    onValueChange = { newCategoryName = it },
                    label = { Text(stringRes("categories", "Name")) },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newCategoryName.isNotBlank()) {
                            appState.db.upsertCategory(
                                activeType,
                                newCategoryName.trim(),
                                allCategories.size.toLong(),
                            )
                            newCategoryName = ""
                            showNewCategoryDialog = false
                        }
                    },
                ) { Text(stringRes("action_add", "Add")) }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategoryDialog = false }) {
                    Text(stringRes("action_cancel", "Cancel"))
                }
            },
        )
    }

    if (showBulkCategoriesDialog) {
        val selectedEntries = allEntries.filter { it.id in selectedIds }
        BulkCategoryDialog(
            categories = visibleCategories,
            initialIds = if (selectedEntries.size == 1) {
                selectedEntries.first().categoryIds.toSet()
            } else {
                emptySet()
            },
            onConfirm = { chosen ->
                selectedEntries.forEach { entry ->
                    appState.db.setEntryCategories(entry.id, chosen.toList())
                }
                showBulkCategoriesDialog = false
                appState.showMessage("${selectedEntries.size} · ${strings.getOrDefault("categories", "Categories")}")
                exitSelection()
            },
            onDismiss = { showBulkCategoriesDialog = false },
        )
    }

    if (showBulkDeleteConfirm) {
        val count = selectedIds.size
        var removeFromLibrary by remember { mutableStateOf(true) }
        var deleteDownloads by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            title = { Text(stringRes("action_remove", "Remove")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringRes("delete_confirmation", "Remove %s?", "$count"))
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { removeFromLibrary = !removeFromLibrary },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = removeFromLibrary, onCheckedChange = { removeFromLibrary = it })
                        Text(
                            if (activeType == MediaType.ANIME) {
                                stringRes("anime_from_library", "Anime from library")
                            } else {
                                stringRes("manga_from_library", "Manga from library")
                            },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { deleteDownloads = !deleteDownloads },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = deleteDownloads, onCheckedChange = { deleteDownloads = it })
                        Text(stringRes("delete_downloaded", "Delete downloaded"))
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    enabled = removeFromLibrary || deleteDownloads,
                    onClick = {
                        selectedIds.forEach { id ->
                            val target = allEntries.firstOrNull { it.id == id }
                            if (deleteDownloads && target != null) {
                                appState.downloadManager.deleteAllDownloadsForEntry(target)
                            }
                            if (removeFromLibrary) appState.db.setFavorite(id, false)
                        }
                        showBulkDeleteConfirm = false
                        appState.showMessage("$count · ${strings.getOrDefault("action_delete", "Removed")}")
                        exitSelection()
                    },
                ) { Text(stringRes("action_delete", "Delete")) }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) {
                    Text(stringRes("action_cancel", "Cancel"))
                }
            },
        )
    }
}

@Composable
private fun BulkActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
    }
}

@Composable
private fun LibraryGroupHeader(label: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(10.dp),
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun LibraryGridCard(
    entry: MediaEntry,
    sourceName: String,
    sourceLang: String,
    downloadedCount: Int,
    nextAiringMillis: Long,
    displayMode: LibraryDisplayMode,
    settings: AppSettings,
    selectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onContinue: () -> Unit,
    onOpenCategories: () -> Unit,
    onMarkAllSeen: () -> Unit,
    onMarkAllUnseen: () -> Unit,
    onDownloadNext5: () -> Unit,
    onMigrate: () -> Unit,
    onRemoveFromLibrary: () -> Unit,
) {
    val strings = LocalStrings.current
    val showContinue = settings.showContinueButton && !selectionMode && entry.unreadOrUnseenCount > 0
    val airingCountdown = remember(nextAiringMillis, strings, settings.dateFormat, settings.showNextEpisodeAiringTime) {
        if (
            settings.showNextEpisodeAiringTime &&
            entry.mediaType == MediaType.ANIME &&
            nextAiringMillis > System.currentTimeMillis()
        ) {
            strings.formatRelativeDateTime(nextAiringMillis, settings.dateFormat, true)
        } else {
            null
        }
    }
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    var menuExpanded by remember { mutableStateOf(false) }

    val wrapperColor = when {
        isSelected -> MaterialTheme.colorScheme.secondary
        isHovered -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> Color.Transparent
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(wrapperColor)
            .then(
                if (isHovered && !isSelected) {
                    Modifier.border(
                        1.5.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        RoundedCornerShape(8.dp),
                    )
                } else {
                    Modifier
                },
            )
            .hoverable(interaction)
            .pointerInput(entry.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            menuExpanded = true
                        }
                    }
                }
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(4.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0x1F888888)),
            ) {
                val cover = entry.effectiveCoverUrl
                if (!cover.isNullOrBlank()) {
                    AsyncImage(
                        model = cover,
                        contentDescription = entry.effectiveTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(if (isSelected) 0.76f else 1f),
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (entry.mediaType == MediaType.ANIME) {
                                Icons.Default.Movie
                            } else {
                                Icons.AutoMirrored.Filled.MenuBook
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }

                // Top-left BadgeGroup: Downloads (tertiary) then Unread/Unseen (secondary)
                val showDownloads = settings.showDownloadedBadge && downloadedCount > 0
                val showUnread = settings.showUnreadBadge && entry.unreadOrUnseenCount > 0
                if (showDownloads || showUnread) {
                    BadgeGroup(
                        modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                    ) {
                        if (showDownloads) {
                            BadgeBox(
                                text = downloadedCount.toString(),
                                color = MaterialTheme.colorScheme.tertiary,
                                textColor = MaterialTheme.colorScheme.onTertiary,
                            )
                        }
                        if (showUnread) {
                            BadgeBox(
                                text = entry.unreadOrUnseenCount.toString(),
                                color = MaterialTheme.colorScheme.secondary,
                                textColor = MaterialTheme.colorScheme.onSecondary,
                            )
                        }
                    }
                }

                // Top-right LanguageBadge or hover overflow trigger
                val isLocal = settings.showLocalBadge && entry.sourceId == 0L
                val showLang = settings.showLangBadge && sourceLang.isNotBlank() && sourceLang != "local"
                if (isHovered && !selectionMode) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                    ) {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(26.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringRes("action_menu", "Menu"),
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                } else if (isLocal || showLang) {
                    BadgeGroup(
                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                    ) {
                        if (isLocal) {
                            BadgeIconBox(
                                icon = Icons.Default.Folder,
                                color = MaterialTheme.colorScheme.tertiary,
                                iconColor = MaterialTheme.colorScheme.onTertiary,
                            )
                        } else {
                            BadgeBox(
                                text = sourceLang.uppercase(Locale.ROOT),
                                color = MaterialTheme.colorScheme.tertiary,
                                textColor = MaterialTheme.colorScheme.onTertiary,
                            )
                        }
                    }
                }

                if (displayMode == LibraryDisplayMode.COMPACT_GRID) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xAA000000)),
                                ),
                            ),
                    )
                    if (!airingCountdown.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.align(Alignment.BottomStart).padding(start = 6.dp, bottom = 38.dp),
                        ) {
                            Text(
                                text = airingCountdown,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = entry.effectiveTitle,
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                shadow = Shadow(
                                    color = Color.Black,
                                    offset = Offset.Zero,
                                    blurRadius = 4f,
                                ),
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (showContinue) {
                            FilledIconButton(
                                onClick = onContinue,
                                shape = RoundedCornerShape(8.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = tr("desktop_resume"),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                } else if (showContinue) {
                    FilledIconButton(
                        onClick = onContinue,
                        shape = RoundedCornerShape(8.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = tr("desktop_resume"),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            if (displayMode == LibraryDisplayMode.COMFORTABLE_GRID) {
                Text(
                    text = entry.effectiveTitle,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onSecondary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    ),
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(4.dp),
                )
            }
        }

        LibraryEntryContextMenu(
            expanded = menuExpanded,
            entry = entry,
            onDismiss = { menuExpanded = false },
            onContinue = onContinue,
            onOpenDetail = onClick,
            onSelect = onLongClick,
            onOpenCategories = onOpenCategories,
            onMarkAllSeen = onMarkAllSeen,
            onMarkAllUnseen = onMarkAllUnseen,
            onDownloadNext5 = onDownloadNext5,
            onMigrate = onMigrate,
            onRemoveFromLibrary = onRemoveFromLibrary,
        )
    }
}

@Composable
private fun LibraryListRow(
    entry: MediaEntry,
    sourceName: String,
    sourceLang: String,
    downloadedCount: Int,
    nextAiringMillis: Long,
    settings: AppSettings,
    selectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onContinue: () -> Unit,
    onOpenCategories: () -> Unit,
    onMarkAllSeen: () -> Unit,
    onMarkAllUnseen: () -> Unit,
    onDownloadNext5: () -> Unit,
    onMigrate: () -> Unit,
    onRemoveFromLibrary: () -> Unit,
) {
    val strings = LocalStrings.current
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    var menuExpanded by remember { mutableStateOf(false) }
    val airingCountdown = remember(nextAiringMillis, strings, settings.dateFormat, settings.showNextEpisodeAiringTime) {
        if (
            settings.showNextEpisodeAiringTime &&
            entry.mediaType == MediaType.ANIME &&
            nextAiringMillis > System.currentTimeMillis()
        ) {
            strings.formatRelativeDateTime(nextAiringMillis, settings.dateFormat, true)
        } else {
            null
        }
    }

    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
        isHovered -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
        else -> Color.Transparent
    }
    val showDownloads = settings.showDownloadedBadge && downloadedCount > 0
    val showUnread = settings.showUnreadBadge && entry.unreadOrUnseenCount > 0
    val showContinue = settings.showContinueButton && !selectionMode && entry.unreadOrUnseenCount > 0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(76.dp)
            .background(bgColor)
            .hoverable(interaction)
            .pointerInput(entry.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            menuExpanded = true
                        }
                    }
                }
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(start = 16.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemCoverBook(
            url = entry.effectiveCoverUrl,
            contentDescription = entry.effectiveTitle,
            modifier = Modifier
                .size(width = 40.dp, height = 60.dp)
                .alpha(if (isSelected) 0.76f else 1f),
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = entry.effectiveTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!airingCountdown.isNullOrBlank()) {
                Text(
                    text = airingCountdown,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
            }
        }
        if (showDownloads || showUnread) {
            Spacer(Modifier.width(8.dp))
            BadgeGroup {
                if (showDownloads) {
                    BadgeBox(
                        text = downloadedCount.toString(),
                        color = MaterialTheme.colorScheme.tertiary,
                        textColor = MaterialTheme.colorScheme.onTertiary,
                    )
                }
                if (showUnread) {
                    BadgeBox(
                        text = entry.unreadOrUnseenCount.toString(),
                        color = MaterialTheme.colorScheme.secondary,
                        textColor = MaterialTheme.colorScheme.onSecondary,
                    )
                }
            }
        }
        if (showContinue) {
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                onClick = onContinue,
                shape = RoundedCornerShape(8.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier.size(28.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = tr("desktop_resume"),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.size(34.dp).alpha(if (isHovered || menuExpanded) 1f else 0.5f),
            ) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = stringRes("action_menu", "Menu"),
                    modifier = Modifier.size(18.dp),
                )
            }
            LibraryEntryContextMenu(
                expanded = menuExpanded,
                entry = entry,
                onDismiss = { menuExpanded = false },
                onContinue = onContinue,
                onOpenDetail = onClick,
                onSelect = onLongClick,
                onOpenCategories = onOpenCategories,
                onMarkAllSeen = onMarkAllSeen,
                onMarkAllUnseen = onMarkAllUnseen,
                onDownloadNext5 = onDownloadNext5,
                onMigrate = onMigrate,
                onRemoveFromLibrary = onRemoveFromLibrary,
            )
        }
    }
}

@Composable
private fun LibraryEntryContextMenu(
    expanded: Boolean,
    entry: MediaEntry,
    onDismiss: () -> Unit,
    onContinue: () -> Unit,
    onOpenDetail: () -> Unit,
    onSelect: () -> Unit,
    onOpenCategories: () -> Unit,
    onMarkAllSeen: () -> Unit,
    onMarkAllUnseen: () -> Unit,
    onDownloadNext5: () -> Unit,
    onMigrate: () -> Unit,
    onRemoveFromLibrary: () -> Unit,
) {
    val dlAmountKey = if (entry.mediaType == MediaType.ANIME) "download_amount_anime" else "download_amount"
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        if (entry.unreadOrUnseenCount > 0) {
            DropdownMenuItem(
                text = { Text(tr("desktop_resume")) },
                leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onContinue()
                },
            )
        }
        DropdownMenuItem(
            text = { Text(stringRes("action_open_in_browser", "Open")) },
            leadingIcon = { Icon(Icons.Default.CollectionsBookmark, contentDescription = null) },
            onClick = {
                onDismiss()
                onOpenDetail()
            },
        )
        DropdownMenuItem(
            text = { Text(stringRes("action_select_all", "Select")) },
            leadingIcon = { Icon(Icons.Default.Checklist, contentDescription = null) },
            onClick = {
                onDismiss()
                onSelect()
            },
        )
        DropdownMenuItem(
            text = { Text(stringRes("categories", "Categories")) },
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Label, contentDescription = null) },
            onClick = {
                onDismiss()
                onOpenCategories()
            },
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = {
                Text(
                    if (entry.mediaType == MediaType.ANIME) {
                        stringRes("action_mark_as_seen", "Mark as watched")
                    } else {
                        stringRes("action_mark_as_read", "Mark as read")
                    },
                )
            },
            leadingIcon = { Icon(Icons.Default.DoneAll, contentDescription = null) },
            onClick = {
                onDismiss()
                onMarkAllSeen()
            },
        )
        DropdownMenuItem(
            text = {
                Text(
                    if (entry.mediaType == MediaType.ANIME) {
                        stringRes("action_mark_as_unseen", "Mark as unwatched")
                    } else {
                        stringRes("action_mark_as_unread", "Mark as unread")
                    },
                )
            },
            leadingIcon = { Icon(Icons.Default.RemoveDone, contentDescription = null) },
            onClick = {
                onDismiss()
                onMarkAllUnseen()
            },
        )
        DropdownMenuItem(
            text = { Text(pluralRes(dlAmountKey, 5, 5)) },
            leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
            onClick = {
                onDismiss()
                onDownloadNext5()
            },
        )
        DropdownMenuItem(
            text = { Text(stringRes("action_migrate", "Migrate")) },
            leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null) },
            onClick = {
                onDismiss()
                onMigrate()
            },
        )
        HorizontalDivider()
        DropdownMenuItem(
            text = {
                Text(
                    stringRes("action_remove", "Remove"),
                    color = MaterialTheme.colorScheme.error,
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            onClick = {
                onDismiss()
                onRemoveFromLibrary()
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibrarySettingsDialog(
    mediaType: MediaType,
    selectedCategoryId: Long?,
    selectedCategoryName: String?,
    effectiveDisplay: EffectiveCategoryDisplay,
    filters: LibraryFilterState,
    availableTrackers: List<Pair<Long, String>>,
    onFiltersChange: (LibraryFilterState) -> Unit,
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var usePerCategory by remember(selectedCategoryId, effectiveDisplay.hasOverride) {
        mutableStateOf(selectedCategoryId != null && effectiveDisplay.hasOverride)
    }
    val updateDisplay: ((AppSettings) -> AppSettings, (CategoryDisplayOverride) -> CategoryDisplayOverride) -> Unit =
        { globalTransform, catTransform ->
            if (usePerCategory && selectedCategoryId != null) {
                onUpdateSettings { s ->
                    val current = s.categorizedDisplaySettings[selectedCategoryId] ?: CategoryDisplayOverride()
                    val updated = s.categorizedDisplaySettings + (selectedCategoryId to catTransform(current))
                    s.copy(categorizedDisplaySettings = updated)
                }
            } else {
                onUpdateSettings(globalTransform)
            }
        }
    val tabs = listOf(
        stringRes("action_filter", "Filter"),
        stringRes("action_sort", "Sort"),
        stringRes("action_display", "Display"),
        stringRes("group", "Group"),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("label_library", "Library"), fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.width(500.dp)) {
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label) },
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier.height(340.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (selectedTab) {
                        0 -> {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TriStateFilterChip(
                                    label = stringRes("label_downloaded", "Downloaded"),
                                    state = if (settings.downloadedOnly) TriState.INCLUDE else filters.downloaded,
                                    enabled = !settings.downloadedOnly,
                                ) {
                                    onFiltersChange(filters.copy(downloaded = filters.downloaded.next()))
                                }
                                TriStateFilterChip(
                                    label = if (mediaType == MediaType.ANIME) {
                                        stringRes("action_filter_unseen", "Unseen")
                                    } else {
                                        stringRes("action_filter_unread", "Unread")
                                    },
                                    state = filters.unread,
                                ) {
                                    onFiltersChange(filters.copy(unread = filters.unread.next()))
                                }
                                TriStateFilterChip(
                                    label = stringRes("label_started", "Started"),
                                    state = filters.started,
                                ) {
                                    onFiltersChange(filters.copy(started = filters.started.next()))
                                }
                                TriStateFilterChip(
                                    label = stringRes("action_filter_bookmarked", "Bookmarked"),
                                    state = filters.bookmarked,
                                ) {
                                    onFiltersChange(filters.copy(bookmarked = filters.bookmarked.next()))
                                }
                                TriStateFilterChip(
                                    label = stringRes("completed", "Completed"),
                                    state = filters.completed,
                                ) {
                                    onFiltersChange(filters.copy(completed = filters.completed.next()))
                                }
                                TriStateFilterChip(
                                    label = stringRes("action_filter_interval_custom", "Customized update frequency"),
                                    state = filters.intervalCustom,
                                ) {
                                    onFiltersChange(filters.copy(intervalCustom = filters.intervalCustom.next()))
                                }
                                TriStateFilterChip(
                                    label = stringRes("action_filter_tracked", "Tracked"),
                                    state = filters.tracked,
                                ) {
                                    onFiltersChange(filters.copy(tracked = filters.tracked.next()))
                                }
                            }
                            if (availableTrackers.isNotEmpty()) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                Text(
                                    text = stringRes("action_filter_tracked", "Tracked"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    availableTrackers.forEach { (trackerId, name) ->
                                        val st = filters.perTracker[trackerId] ?: TriState.OFF
                                        TriStateFilterChip(label = name, state = st) {
                                            val next = st.next()
                                            val updated = filters.perTracker.toMutableMap()
                                            if (next == TriState.OFF) {
                                                updated.remove(trackerId)
                                            } else {
                                                updated[trackerId] = next
                                            }
                                            onFiltersChange(filters.copy(perTracker = updated))
                                        }
                                    }
                                }
                            }
                            if (filters.activeCount > 0) {
                                TextButton(onClick = { onFiltersChange(LibraryFilterState()) }) {
                                    Text(stringRes("action_reset", "Reset"))
                                }
                            }
                        }

                        1 -> {
                            if (selectedCategoryId != null && !selectedCategoryName.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    DialogCheckboxRow(
                                        label = "${stringRes("categorized_display_settings", "Per-category settings")} ($selectedCategoryName)",
                                        checked = usePerCategory,
                                    ) { enabled ->
                                        usePerCategory = enabled
                                        if (!enabled) {
                                            onUpdateSettings { s ->
                                                s.copy(
                                                    categorizedDisplaySettings =
                                                        s.categorizedDisplaySettings - selectedCategoryId,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = effectiveDisplay.sortAsc,
                                    onClick = {
                                        updateDisplay(
                                            { it.copy(librarySortAsc = true) },
                                            { it.copy(sortAsc = true) },
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.ArrowUpward,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = { Text(stringRes("desktop_sort_asc", "A → Z")) },
                                )
                                FilterChip(
                                    selected = !effectiveDisplay.sortAsc,
                                    onClick = {
                                        updateDisplay(
                                            { it.copy(librarySortAsc = false) },
                                            { it.copy(sortAsc = false) },
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.ArrowDownward,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = { Text(stringRes("desktop_sort_desc", "Z → A")) },
                                )
                            }
                            LibrarySortMode.entries.forEach { mode ->
                                val sortLabel = when {
                                    mode == LibrarySortMode.FETCH_DATE && mediaType == MediaType.MANGA ->
                                        stringRes("action_sort_chapter_fetch_date", mode.displayName)
                                    mode == LibrarySortMode.LAST_READ && mediaType == MediaType.ANIME ->
                                        stringRes("action_sort_last_seen", mode.displayName)
                                    mode == LibrarySortMode.LAST_UPDATE && mediaType == MediaType.ANIME ->
                                        stringRes("action_sort_last_anime_update", mode.displayName)
                                    mode == LibrarySortMode.UNREAD_COUNT && mediaType == MediaType.ANIME ->
                                        stringRes("action_sort_unseen_count", mode.displayName)
                                    mode == LibrarySortMode.TOTAL_COUNT && mediaType == MediaType.ANIME ->
                                        stringRes("action_sort_total_episodes", mode.displayName)
                                    mode == LibrarySortMode.LATEST_CHAPTER && mediaType == MediaType.ANIME ->
                                        stringRes("action_sort_latest_episode", mode.displayName)
                                    else -> mode.localizedLabel()
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            updateDisplay(
                                                { it.copy(librarySortMode = mode) },
                                                { it.copy(sortMode = mode) },
                                            )
                                        }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = effectiveDisplay.sortMode == mode,
                                        onClick = {
                                            updateDisplay(
                                                { it.copy(librarySortMode = mode) },
                                                { it.copy(sortMode = mode) },
                                            )
                                        },
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(sortLabel, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }

                        2 -> {
                            if (selectedCategoryId != null && !selectedCategoryName.isNullOrBlank()) {
                                DialogCheckboxRow(
                                    label = "${stringRes("categorized_display_settings", "Per-category settings")} ($selectedCategoryName)",
                                    checked = usePerCategory,
                                ) { enabled ->
                                    usePerCategory = enabled
                                    if (!enabled) {
                                        onUpdateSettings { s ->
                                            s.copy(
                                                categorizedDisplaySettings =
                                                    s.categorizedDisplaySettings - selectedCategoryId,
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = stringRes("action_display_mode", "Display mode"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                LibraryDisplayMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = effectiveDisplay.displayMode == mode,
                                        onClick = {
                                            updateDisplay(
                                                { it.copy(libraryDisplayMode = mode) },
                                                { it.copy(displayMode = mode) },
                                            )
                                        },
                                        label = { Text(mode.localizedLabel()) },
                                    )
                                }
                            }
                            val colsVal = if (effectiveDisplay.columns == 0) {
                                stringRes("label_auto", "Auto")
                            } else {
                                effectiveDisplay.columns.toString()
                            }
                            Text(
                                "${stringRes("pref_library_columns", "Items per row")}: $colsVal",
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Slider(
                                value = effectiveDisplay.columns.toFloat(),
                                onValueChange = { v ->
                                    val c = v.roundToInt().coerceIn(0, 10)
                                    updateDisplay(
                                        { it.copy(libraryColumns = c) },
                                        { it.copy(columns = c) },
                                    )
                                },
                                valueRange = 0f..10f,
                                steps = 9,
                            )
                            DialogCheckboxRow(
                                stringRes("action_display_download_badge", "Downloaded badge"),
                                settings.showDownloadedBadge,
                            ) { v ->
                                onUpdateSettings { it.copy(showDownloadedBadge = v) }
                            }
                            DialogCheckboxRow(
                                if (mediaType == MediaType.ANIME) {
                                    stringRes("action_display_unseen_badge", "Unseen badge")
                                } else {
                                    stringRes("action_display_unread_badge", "Unread badge")
                                },
                                settings.showUnreadBadge,
                            ) { v ->
                                onUpdateSettings { it.copy(showUnreadBadge = v) }
                            }
                            DialogCheckboxRow(
                                stringRes("action_display_local_badge", "Local source"),
                                settings.showLocalBadge,
                            ) { v ->
                                onUpdateSettings { it.copy(showLocalBadge = v) }
                            }
                            DialogCheckboxRow(
                                stringRes("action_display_language_badge", "Language"),
                                settings.showLangBadge,
                            ) { v ->
                                onUpdateSettings { it.copy(showLangBadge = v) }
                            }
                            DialogCheckboxRow(
                                stringRes("action_display_show_continue_reading_button", "Continue button"),
                                settings.showContinueButton,
                            ) { v ->
                                onUpdateSettings { it.copy(showContinueButton = v) }
                            }
                            DialogCheckboxRow(
                                stringRes("action_display_show_tabs", "Show category tabs"),
                                settings.showCategoryTabs,
                            ) { v ->
                                onUpdateSettings { it.copy(showCategoryTabs = v) }
                            }
                            DialogCheckboxRow(
                                stringRes("action_display_show_number_of_items", "Show number of items"),
                                settings.showCategoryCounts,
                            ) { v ->
                                onUpdateSettings { it.copy(showCategoryCounts = v) }
                            }
                        }

                        3 -> {
                            LibraryGroupMode.entries.forEach { mode ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onUpdateSettings { it.copy(libraryGroupMode = mode) } }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = settings.libraryGroupMode == mode,
                                        onClick = { onUpdateSettings { it.copy(libraryGroupMode = mode) } },
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(mode.localizedLabel(), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text(stringRes("action_ok", "OK")) }
        },
    )
}

@Composable
private fun TriStateFilterChip(
    label: String,
    state: TriState,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val selected = state != TriState.OFF
    val colors = when (state) {
        TriState.EXCLUDE -> FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onErrorContainer,
        )

        else -> FilterChipDefaults.filterChipColors()
    }
    FilterChip(
        selected = selected,
        enabled = enabled,
        onClick = onClick,
        colors = colors,
        leadingIcon = when (state) {
            TriState.INCLUDE -> {
                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
            }

            TriState.EXCLUDE -> {
                { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp)) }
            }

            TriState.OFF -> null
        },
        label = { Text(label) },
    )
}

@Composable
private fun DialogCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun BulkCategoryDialog(
    categories: List<CategoryItem>,
    initialIds: Set<Long>,
    onConfirm: (Set<Long>) -> Unit,
    onDismiss: () -> Unit,
) {
    var chosen by remember { mutableStateOf(initialIds) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringRes("action_edit_categories", "Edit categories")) },
        text = {
            if (categories.isEmpty()) {
                Text(stringRes("no_results_found", "No categories"))
            } else {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    categories.forEach { cat ->
                        val checked = cat.id in chosen
                        DialogCheckboxRow(label = cat.name, checked = checked) { v ->
                            chosen = if (v) chosen + cat.id else chosen - cat.id
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(chosen) }) { Text(stringRes("action_save", "Save")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
        },
    )
}

private fun sortEntries(
    entries: List<MediaEntry>,
    sortMode: LibrarySortMode,
    asc: Boolean,
    tracksByEntry: Map<Long, List<TrackItem>>,
    latestFetchDates: Map<Long, Long>,
    airingTimes: Map<Long, Long>,
    randomSeed: Long,
): List<MediaEntry> {
    if (sortMode == LibrarySortMode.RANDOM) {
        return entries.shuffled(Random(randomSeed))
    }
    if (sortMode == LibrarySortMode.AIRING_TIME) {
        val now = System.currentTimeMillis()
        val withAiring = entries.filter { (airingTimes[it.id] ?: 0L) > now }
        val withoutAiring = entries.filterNot { (airingTimes[it.id] ?: 0L) > now }
        val sortedWith = withAiring.sortedBy { airingTimes[it.id] ?: Long.MAX_VALUE }
        val sortedWithout = withoutAiring.sortedBy { it.effectiveTitle.lowercase(Locale.ROOT) }
        return if (asc) sortedWith + sortedWithout else sortedWith.reversed() + sortedWithout
    }
    val comparator: Comparator<MediaEntry> = when (sortMode) {
        LibrarySortMode.ALPHABETICAL -> compareBy { it.effectiveTitle.lowercase(Locale.ROOT) }

        LibrarySortMode.LAST_UPDATE -> compareBy { it.lastUpdatedAt }

        LibrarySortMode.DATE_ADDED -> compareBy { it.dateAdded }

        LibrarySortMode.UNREAD_COUNT -> compareBy { it.unreadOrUnseenCount }

        LibrarySortMode.TOTAL_COUNT -> compareBy { it.totalCount }

        LibrarySortMode.LAST_READ -> compareBy { it.lastReadAt }

        LibrarySortMode.LATEST_CHAPTER -> compareBy { it.latestItemDate }

        LibrarySortMode.FETCH_DATE -> compareBy { latestFetchDates[it.id] ?: 0L }

        LibrarySortMode.TRACKER_SCORE -> compareBy { entry ->
            tracksByEntry[entry.id].orEmpty().map { it.score }.filter { it > 0.0 }.average().let {
                if (it.isNaN()) 0.0 else it
            }
        }

        LibrarySortMode.AIRING_TIME, LibrarySortMode.RANDOM -> compareBy { it.id }
    }
    return entries.sortedWith(if (asc) comparator else comparator.reversed())
}

private fun libraryLocalizedStatus(status: Int, strings: DesktopStrings): String =
    strings.getOrDefault(MediaStatus.labelKey(status), MediaStatus.englishLabel(status))

private fun buildGroups(
    entries: List<MediaEntry>,
    groupMode: LibraryGroupMode,
    categories: List<CategoryItem>,
    tracksByEntry: Map<Long, List<TrackItem>>,
    appState: DesktopAppState,
    strings: DesktopStrings,
): List<LibraryGroup> = when (groupMode) {
    LibraryGroupMode.DEFAULT, LibraryGroupMode.UNGROUPED -> {
        listOf(LibraryGroup(key = "all", label = strings.getOrDefault("all", "All"), entries = entries))
    }

    LibraryGroupMode.SOURCE -> {
        entries.groupBy { appState.resolveEntrySourceName(it) }
            .entries.sortedBy { it.key.lowercase(Locale.ROOT) }
            .map { LibraryGroup(key = "src_${it.key}", label = it.key, entries = it.value) }
    }

    LibraryGroupMode.TAG -> {
        val catMap = categories.associateBy { it.id }
        val untaggedLabel = strings.getOrDefault("unknown", "Unknown")
        val bucket = linkedMapOf<String, MutableList<MediaEntry>>()
        entries.forEach { entry ->
            val tags = entry.effectiveGenres.ifEmpty {
                entry.categoryIds.mapNotNull { catMap[it]?.name }
            }.ifEmpty { listOf(untaggedLabel) }
            tags.forEach { tag ->
                bucket.getOrPut(tag) { mutableListOf() }.add(entry)
            }
        }
        bucket.entries.sortedBy { it.key.lowercase(Locale.ROOT) }
            .map { LibraryGroup(key = "tag_${it.key}", label = it.key, entries = it.value) }
    }

    LibraryGroupMode.STATUS -> {
        entries.groupBy { libraryLocalizedStatus(it.status, strings) }
            .entries.sortedBy { it.key.lowercase(Locale.ROOT) }
            .map { LibraryGroup(key = "st_${it.key}", label = it.key, entries = it.value) }
    }

    LibraryGroupMode.TRACKER -> {
        val untrackedLabel = strings.getOrDefault("unknown", "Untracked")
        val bucket = linkedMapOf<String, MutableList<MediaEntry>>()
        entries.forEach { entry ->
            val trackers = tracksByEntry[entry.id].orEmpty()
            if (trackers.isEmpty()) {
                bucket.getOrPut(untrackedLabel) { mutableListOf() }.add(entry)
            } else {
                trackers.forEach { tr ->
                    val name = appState.trackerManager.trackerById(tr.trackerId)?.name ?: "Tracker #${tr.trackerId}"
                    bucket.getOrPut(name) { mutableListOf() }.add(entry)
                }
            }
        }
        bucket.entries.sortedBy { it.key.lowercase(Locale.ROOT) }
            .map { LibraryGroup(key = "tr_${it.key}", label = it.key, entries = it.value) }
    }
}
