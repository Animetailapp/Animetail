package eu.kanade.presentation.library.anime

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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.roundToInt
import com.animetail.desktop.ui.screens.EffectiveCategoryDisplay
import com.animetail.desktop.ui.screens.SecretCategoryLock
import com.animetail.desktop.ui.screens.resolveCategoryDisplay
import eu.kanade.presentation.library.DeleteLibraryEntryDialog
import eu.kanade.presentation.library.components.BulkActionButton
import eu.kanade.presentation.library.components.LibraryGroupHeader
import eu.kanade.presentation.library.components.LibraryOverflowMenu
import eu.kanade.presentation.library.components.NothingDueBanner
import eu.kanade.presentation.library.components.LibraryGridCard
import eu.kanade.presentation.library.components.LibraryListRow
import eu.kanade.presentation.updates.LibraryUpdateBanner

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
    val secretUnlocked by SecretCategoryLock.unlocked.collectAsState()
    var showPinPromptForHidden by remember { mutableStateOf(false) }
    var showNothingDueBanner by remember { mutableStateOf(false) }

    LaunchedEffect(activeType) {
        SecretCategoryLock.onHomeTabShown("LIBRARY_${activeType.name}")
    }

    LaunchedEffect(appState.libraryUpdater) {
        appState.libraryUpdater.onNothingDue = { kind ->
            if (kind == null || kind == activeType) {
                showNothingDueBanner = true
            }
        }
    }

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
    val secretCategoryIds = remember(dbVersion, activeType) {
        runCatching { appState.db.getSecretCategoryIds(activeType) }.getOrDefault(emptySet())
    }
    val hiddenCategoryIds = remember(allCategories) {
        allCategories.filter { it.hidden }.mapTo(hashSetOf()) { it.id }
    }
    val effectiveUnlocked = showHiddenCategories || secretUnlocked
    val visibleCategories = remember(allCategories, effectiveUnlocked, secretCategoryIds) {
        allCategories.filter { cat ->
            val isSecret = cat.id in secretCategoryIds
            when {
                isSecret -> effectiveUnlocked
                cat.hidden -> showHiddenCategories
                else -> true
            }
        }
    }

    LaunchedEffect(effectiveUnlocked, selectedCategoryId, hiddenCategoryIds, secretCategoryIds) {
        if (!effectiveUnlocked && selectedCategoryId != null &&
            (selectedCategoryId in hiddenCategoryIds || selectedCategoryId in secretCategoryIds)
        ) {
            selectedCategoryId = null
        }
    }

    val allEntries = remember(dbVersion, activeType) { appState.db.getLibraryEntries(activeType) }
    val visibleEntries = remember(allEntries, showHiddenCategories, secretUnlocked, hiddenCategoryIds, secretCategoryIds) {
        allEntries.filter { entry ->
            if (!secretUnlocked && secretCategoryIds.isNotEmpty() && entry.categoryIds.any { it in secretCategoryIds }) {
                return@filter false
            }
            if (!showHiddenCategories && hiddenCategoryIds.isNotEmpty() &&
                entry.categoryIds.isNotEmpty() && entry.categoryIds.all { it in hiddenCategoryIds }
            ) {
                return@filter false
            }
            true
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
        val bySearch = LibrarySearchEngine.filter(
            entries = byCat,
            query = searchQuery,
            sourceNameResolver = { appState.resolveEntrySourceName(it) },
            isTrackedResolver = { !tracksByEntry[it.id].isNullOrEmpty() },
            isDownloadedResolver = { (downloadedCounts[it.id] ?: 0) > 0 },
        )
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
        Box(
            modifier = Modifier.fillMaxWidth().clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (!selectionMode && SecretCategoryLock.registerTap()) {
                    if (secretUnlocked || showHiddenCategories) {
                        SecretCategoryLock.lock()
                        showHiddenCategories = false
                    } else if (
                        settings.secretCategoriesRequireAuth &&
                        settings.appLockEnabled &&
                        settings.appLockPinHash.isNotBlank()
                    ) {
                        showPinPromptForHidden = true
                    } else {
                        SecretCategoryLock.unlock()
                        showHiddenCategories = true
                    }
                }
            },
        ) {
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
                                showNothingDueBanner = false
                                if (updateProgress.isRunning) {
                                    appState.libraryUpdater.stop()
                                } else {
                                    appState.libraryUpdater.startGlobalUpdate(activeType)
                                }
                            },
                        )
                        val activeCat = selectedCategoryId?.let { id -> allCategories.firstOrNull { it.id == id } }
                        if (activeCat != null && !updateProgress.isRunning) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        strings.getOrDefault(
                                            "library_menu_update_category",
                                            "Update \"%1\$s\"",
                                            activeCat.name,
                                        ),
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Filled.Label, contentDescription = null)
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showNothingDueBanner = false
                                    appState.libraryUpdater.startCategoryUpdate(activeType, activeCat.id)
                                },
                            )
                        }
                        if (!updateProgress.isRunning && settings.libraryUpdateSkipOutsideInterval) {
                            DropdownMenuItem(
                                text = { Text(stringRes("library_menu_check_every_entry", "Check everything now")) },
                                leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showNothingDueBanner = false
                                    appState.libraryUpdater.startCheckEverythingUpdate(activeType)
                                },
                            )
                        }
                        if (settings.syncYomiUrl.isNotBlank() || settings.googleDriveToken.isNotBlank()) {
                            DropdownMenuItem(
                                text = { Text(stringRes("sync_library", "Sync library")) },
                                leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    if (settings.syncYomiUrl.isNotBlank()) {
                                        appState.launchSyncYomiNow()
                                    }
                                    if (settings.googleDriveToken.isNotBlank()) {
                                        appState.launchGoogleDriveSyncNow()
                                    }
                                },
                            )
                        }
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
                                    !secretUnlocked &&
                                    settings.secretCategoriesRequireAuth &&
                                    settings.appLockEnabled &&
                                    settings.appLockPinHash.isNotBlank()
                                ) {
                                    showPinPromptForHidden = true
                                } else {
                                    val next = !(showHiddenCategories || secretUnlocked)
                                    showHiddenCategories = next
                                    if (next) SecretCategoryLock.unlock() else SecretCategoryLock.lock()
                                }
                            },
                        )
                    }
                }
            },
        )
        }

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

        if (showNothingDueBanner && !updateProgress.isRunning) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringRes(
                            "library_update_nothing_due",
                            "Nothing due today: no entry expects something new.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            showNothingDueBanner = false
                            appState.libraryUpdater.startCheckEverythingUpdate(activeType)
                        },
                    ) {
                        Text(stringRes("library_menu_check_every_entry", "Check everything now"))
                    }
                    IconButton(
                        onClick = { showNothingDueBanner = false },
                        modifier = Modifier.size(24.dp),
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringRes("action_cancel", "Close"),
                            modifier = Modifier.size(16.dp),
                        )
                    }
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
                            SecretCategoryLock.unlock()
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
        val containsOnlyLocal = selectedIds.isNotEmpty() && selectedIds.all { id ->
            allEntries.firstOrNull { it.id == id }?.sourceId == 0L
        }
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
                    if (!containsOnlyLocal) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { deleteDownloads = !deleteDownloads },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = deleteDownloads, onCheckedChange = { deleteDownloads = it })
                            Text(
                                if (activeType == MediaType.ANIME) {
                                    stringRes("downloaded_episodes", "Downloaded episodes")
                                } else {
                                    stringRes("downloaded_chapters", "Downloaded chapters")
                                },
                            )
                        }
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

