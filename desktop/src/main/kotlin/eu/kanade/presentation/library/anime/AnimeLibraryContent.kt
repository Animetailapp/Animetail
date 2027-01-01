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
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.TrackItem
import com.animetail.desktop.data.getAllAiringTimesByEntryId
import com.animetail.desktop.data.getChapterItems
import com.animetail.desktop.data.getEpisodeItems
import com.animetail.desktop.data.setFavoriteByEntry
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
import eu.kanade.presentation.library.DeleteLibraryEntryDialog
import eu.kanade.presentation.library.components.BulkActionButton
import eu.kanade.presentation.library.components.GlobalSearchItem
import eu.kanade.presentation.library.components.LibraryGridCard
import eu.kanade.presentation.library.components.LibraryGroupHeader
import eu.kanade.presentation.library.components.LibraryListRow
import eu.kanade.presentation.library.components.LibraryOverflowMenu
import eu.kanade.presentation.library.components.LibraryTabs
import eu.kanade.presentation.library.components.LibraryToolbar
import eu.kanade.presentation.library.components.NothingDueBanner
import eu.kanade.presentation.library.manga.MangaLibraryCompactGrid
import eu.kanade.presentation.library.manga.MangaLibraryList
import eu.kanade.presentation.library.manga.MangaLibraryPager
import eu.kanade.presentation.library.manga.MangaLibrarySettingsDialog
import eu.kanade.presentation.updates.LibraryUpdateBanner
import eu.kanade.tachiyomi.ui.library.SecretCategoryFilter
import eu.kanade.tachiyomi.ui.library.anime.AnimeLibraryItem
import eu.kanade.tachiyomi.ui.library.manga.MangaLibraryItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import mihon.domain.library.model.search.QueryNode
import mihon.feature.library.matches
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.library.anime.LibraryAnime
import tachiyomi.domain.library.manga.LibraryManga
import tachiyomi.presentation.core.components.material.PullRefresh
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Port of Android `SecretCategoryLock` (`SecretCategories.kt`):
 * - Shared lock state across Anime and Manga libraries.
 * - Unlocks on 5 rapid taps within 1500ms or via the overflow menu.
 * - Auto-locks when switching away to another top-level destination (`onHomeTabShown`).
 */
object SecretCategoryLock {
    private const val REQUIRED_TAPS = 5
    private const val TAP_WINDOW_MS = 1500L

    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    @Volatile
    private var shownTabKey: String? = null

    private var tapCount = 0
    private var lastTapMs = 0L

    fun unlock() {
        _unlocked.value = true
    }

    fun lock() {
        _unlocked.value = false
        tapCount = 0
    }

    fun onHomeTabShown(tabKey: String) {
        if (shownTabKey != null && tabKey != shownTabKey) {
            lock()
        }
        shownTabKey = tabKey
    }

    /** Registers a tap on the Library title; returns `true` on the 5th rapid tap. */
    fun registerTap(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (nowMs - lastTapMs > TAP_WINDOW_MS) {
            tapCount = 1
        } else {
            tapCount++
        }
        lastTapMs = nowMs
        if (tapCount >= REQUIRED_TAPS) {
            tapCount = 0
            return true
        }
        return false
    }

    fun isEntryLocked(entry: MediaEntry, secretCategoryIds: Set<Long>): Boolean {
        if (_unlocked.value || secretCategoryIds.isEmpty()) return false
        return entry.categoryIds.any { it in secretCategoryIds }
    }
}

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

@Composable
fun LibraryScreen(appState: DesktopAppState, mediaType: MediaType = MediaType.ANIME) {
    val strings = LocalStrings.current
    val dbVersion by appState.sqlDelight.changes.collectAsState()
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

    val allCategories = remember(dbVersion, activeType) {
        appState.sqlDelight.getCategories(activeType).filterNot { it.id == 0L && it.name.isBlank() }
    }
    val secretCategoryIds = remember(dbVersion, activeType) {
        runCatching { appState.sqlDelight.getSecretCategoryIds(activeType) }.getOrDefault(emptySet())
    }
    val hiddenCategoryIds = remember(allCategories) {
        allCategories.filter { it.hidden }.mapTo(hashSetOf()) { it.id }
    }
    val effectiveUnlocked = showHiddenCategories || secretUnlocked
    val visibleCategories = remember(allCategories, effectiveUnlocked, secretCategoryIds, showHiddenCategories) {
        SecretCategoryFilter.filterVisibleCategories(
            allCategories = allCategories,
            secretCategoryIds = secretCategoryIds,
            unlocked = effectiveUnlocked,
            showHidden = showHiddenCategories,
        )
    }

    LaunchedEffect(effectiveUnlocked, selectedCategoryId, hiddenCategoryIds, secretCategoryIds) {
        if (!effectiveUnlocked && selectedCategoryId != null &&
            (selectedCategoryId in hiddenCategoryIds || selectedCategoryId in secretCategoryIds)
        ) {
            selectedCategoryId = null
        }
    }

    val allEntries = remember(dbVersion, activeType) {
        appState.sqlDelight.getLibraryEntries(activeType, appState.extrasStore)
    }
    val visibleEntries =
        remember(allEntries, showHiddenCategories, secretUnlocked, hiddenCategoryIds, secretCategoryIds) {
            SecretCategoryFilter.withoutSecretEntries(allEntries, secretCategoryIds, secretUnlocked).filter { entry ->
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
        allEntries.associate { it.id to appState.sqlDelight.getTracksByEntryId(it.mediaType, it.id) }
    }

    val availableTrackers = remember(tracksByEntry) {
        tracksByEntry.values.flatten()
            .map { it.trackerId }
            .distinct()
            .sorted()
            .map { tid -> tid to (appState.trackerManager.trackerById(tid)?.name ?: "#$tid") }
    }

    val airingTimes = remember(dbVersion, activeType) {
        runCatching {
            appState.sqlDelight.getAllAiringTimesByEntryId(activeType, appState.extrasStore)
        }.getOrDefault(emptyMap())
    }

    val latestFetchDates = remember(dbVersion, activeType) {
        runCatching { appState.sqlDelight.getLatestFetchDates(activeType) }.getOrDefault(emptyMap())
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
        val bySearch = filterLibraryEntriesByQuery(
            entries = byCat,
            query = searchQuery,
            sourceNameResolver = { appState.resolveEntrySourceName(it) },
            sourceLanguageResolver = { sourceLangMap[it.sourceId].orEmpty() },
            downloadCountResolver = { downloadedCounts[it.id] ?: 0 },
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
            val eps = appState.sqlDelight.getEpisodeItems(entry.id)
            val target = eps.sortedWith(compareBy({ it.episodeNumber }, { it.sourceOrder }))
                .firstOrNull { !it.seen }
                ?: eps.firstOrNull()
            if (target != null) {
                appState.openPlayer(entry, target, eps)
            } else {
                appState.push(DesktopRoute.Detail(entry))
            }
        } else {
            val chs = appState.sqlDelight.getChapterItems(entry.id)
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
        LibraryToolbar(
            title = if (activeType == MediaType.ANIME) {
                stringRes("label_anime", "Anime")
            } else {
                stringRes("label_manga", "Manga")
            },
            countBadge = filtered.size,
            searchQuery = searchQuery,
            onSearchQueryChange = { searchQuery = it },
            filtersActive = filters.activeCount > 0,
            selectionMode = selectionMode,
            selectedCount = selectedIds.size,
            onCancelSelection = exitSelection,
            onSelectAll = { selectedIds = filtered.mapTo(hashSetOf()) { it.id } },
            onSelectInverse = {
                val allIds = filtered.mapTo(hashSetOf()) { it.id }
                val inverted = allIds - selectedIds
                selectedIds = inverted
                if (inverted.isEmpty()) selectionMode = false
            },
            onOpenFilters = { showSettingsDialog = true },
            onTitleTap = {
                if (SecretCategoryLock.registerTap()) {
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
            overflowMenu = {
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

        if (settings.showCategoryTabs &&
            settings.libraryGroupMode == LibraryGroupMode.DEFAULT &&
            visibleCategories.isNotEmpty()
        ) {
            LibraryTabs(
                categories = visibleCategories,
                entries = visibleEntries,
                selectedCategoryId = selectedCategoryId,
                showCategoryCounts = settings.showCategoryCounts,
                secretCategoryIds = secretCategoryIds,
                onSelectCategory = { selectedCategoryId = it },
            )
        }

        if (searchQuery.isNotBlank()) {
            GlobalSearchItem(
                searchQuery = searchQuery,
                localResultCount = filtered.size,
                onClick = {
                    appState.push(DesktopRoute.Browse(initialQuery = searchQuery.trim(), initialTab = 2))
                },
            )
        }

        val markEntryAllSeen: (MediaEntry, Boolean) -> Unit = { entry, completed ->
            if (entry.mediaType == MediaType.ANIME) {
                appState.sqlDelight.getEpisodeItems(entry.id).forEach { ep ->
                    if (ep.seen != completed) appState.sqlDelight.updateEpisodeById(ep.id, seen = completed)
                }
            } else {
                appState.sqlDelight.getChapterItems(entry.id).forEach { ch ->
                    if (ch.read != completed) appState.sqlDelight.updateChapterById(ch.id, read = completed)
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
                val next = appState.sqlDelight.getEpisodeItems(entry.id)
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
                val next = appState.sqlDelight.getChapterItems(entry.id)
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

        PullRefresh(
            refreshing = updateProgress.isRunning,
            enabled = !updateProgress.isRunning,
            onRefresh = { appState.libraryUpdater.startGlobalUpdate(activeType) },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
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
                } else {
                    val showHeaders = settings.libraryGroupMode != LibraryGroupMode.DEFAULT &&
                        settings.libraryGroupMode != LibraryGroupMode.UNGROUPED
                    val onItemClick: (MediaEntry) -> Unit = { entry ->
                        if (selectionMode) toggleSelected(entry.id) else appState.push(DesktopRoute.Detail(entry))
                    }
                    val onItemLongClick: (MediaEntry) -> Unit = { entry ->
                        selectionMode = true
                        selectedIds = selectedIds + entry.id
                    }
                    val onItemCategories: (MediaEntry) -> Unit = { entry ->
                        selectedIds = setOf(entry.id)
                        showBulkCategoriesDialog = true
                    }
                    val onItemRemove: (MediaEntry) -> Unit = { entry ->
                        selectedIds = setOf(entry.id)
                        showBulkDeleteConfirm = true
                    }
                    if (activeType == MediaType.ANIME) {
                        AnimeLibraryPager(
                            displayMode = effectiveDisplay.displayMode,
                            groups = groups,
                            showHeaders = showHeaders,
                            columns = effectiveDisplay.columns,
                            settings = settings,
                            sourceNameResolver = { appState.resolveEntrySourceName(it) },
                            sourceLangMap = sourceLangMap,
                            downloadedCounts = downloadedCounts,
                            airingTimesMillis = airingTimes.mapValues { it.value.nextAiringTime },
                            selectionMode = selectionMode,
                            selectedIds = selectedIds,
                            onClick = onItemClick,
                            onLongClick = onItemLongClick,
                            onContinue = onContinueEntry,
                            onOpenCategories = onItemCategories,
                            onMarkAllSeen = { markEntryAllSeen(it, true) },
                            onMarkAllUnseen = { markEntryAllSeen(it, false) },
                            onDownloadNext5 = { downloadNextForEntry(it, 5) },
                            onMigrate = { appState.push(DesktopRoute.Migration(it)) },
                            onRemoveFromLibrary = onItemRemove,
                        )
                    } else {
                        MangaLibraryPager(
                            displayMode = effectiveDisplay.displayMode,
                            groups = groups,
                            showHeaders = showHeaders,
                            columns = effectiveDisplay.columns,
                            settings = settings,
                            sourceNameResolver = { appState.resolveEntrySourceName(it) },
                            sourceLangMap = sourceLangMap,
                            downloadedCounts = downloadedCounts,
                            selectionMode = selectionMode,
                            selectedIds = selectedIds,
                            onClick = onItemClick,
                            onLongClick = onItemLongClick,
                            onContinue = onContinueEntry,
                            onOpenCategories = onItemCategories,
                            onMarkAllRead = { markEntryAllSeen(it, true) },
                            onMarkAllUnread = { markEntryAllSeen(it, false) },
                            onDownloadNext5 = { downloadNextForEntry(it, 5) },
                            onMigrate = { appState.push(DesktopRoute.Migration(it)) },
                            onRemoveFromLibrary = onItemRemove,
                        )
                    }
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
                                    appState.sqlDelight.getEpisodeItems(entry.id).forEach { ep ->
                                        if (!ep.seen) appState.sqlDelight.updateEpisodeById(ep.id, seen = true)
                                    }
                                } else {
                                    appState.sqlDelight.getChapterItems(entry.id).forEach { ch ->
                                        if (!ch.read) appState.sqlDelight.updateChapterById(ch.id, read = true)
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
                                    appState.sqlDelight.getEpisodeItems(entry.id).forEach { ep ->
                                        if (ep.seen) appState.sqlDelight.updateEpisodeById(ep.id, seen = false)
                                    }
                                } else {
                                    appState.sqlDelight.getChapterItems(entry.id).forEach { ch ->
                                        if (ch.read) appState.sqlDelight.updateChapterById(ch.id, read = false)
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
                                                val next = appState.sqlDelight.getEpisodeItems(entry.id)
                                                    .sortedBy { it.episodeNumber }
                                                    .filter { !it.seen }
                                                    .take(limit)
                                                if (next.isNotEmpty()) {
                                                    appState.downloadManager.enqueueEpisodes(entry, next)
                                                    queued += next.size
                                                }
                                            } else {
                                                val next = appState.sqlDelight.getChapterItems(entry.id)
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
        if (activeType == MediaType.MANGA) {
            MangaLibrarySettingsDialog(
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
        } else {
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
                            appState.sqlDelight.upsertCategory(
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
                    appState.sqlDelight.setEntryCategoriesById(entry.mediaType, entry.id, chosen.toList())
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
                            if (removeFromLibrary && target != null) {
                                appState.sqlDelight.setFavoriteByEntry(target, false)
                            }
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

internal fun MediaEntry.toAnimeLibraryItem(
    sourceName: String,
    sourceLanguage: String = "",
    downloadCount: Int = 0,
): AnimeLibraryItem {
    val seenCount = (totalCount - unreadOrUnseenCount).coerceAtLeast(0).toLong()
    val unseen = unreadOrUnseenCount.coerceAtLeast(0).toLong()
    val isLocal = sourceId == 0L
    val anime = Anime.create().copy(
        id = id,
        source = sourceId,
        favorite = favorite,
        dateAdded = dateAdded,
        url = url,
        ogTitle = effectiveTitle,
        ogArtist = effectiveArtist,
        ogAuthor = effectiveAuthor,
        ogDescription = effectiveDescription,
        ogGenre = effectiveGenres,
        ogStatus = status.toLong(),
        thumbnailUrl = effectiveCoverUrl,
        backgroundUrl = customBackgroundPath ?: backgroundUrl,
        notes = notes,
    )
    return AnimeLibraryItem(
        libraryAnime = LibraryAnime(
            anime = anime,
            category = categoryIds.firstOrNull() ?: 0L,
            totalCount = totalCount.toLong(),
            seenCount = seenCount,
            bookmarkCount = if (hasBookmarked) 1L else 0L,
            fillermarkCount = 0L,
            latestUpload = latestItemDate,
            episodeFetchedAt = lastUpdatedAt,
            lastSeen = lastReadAt,
        ),
        downloadCount = downloadCount,
        unseenCount = unseen,
        isLocal = isLocal,
        sourceName = sourceName,
        sourceLanguage = sourceLanguage,
        badges = AnimeLibraryItem.Badges(
            downloadCount = downloadCount,
            unseenCount = unseen,
            isLocal = isLocal,
            sourceLanguage = sourceLanguage,
        ),
    )
}

internal fun MediaEntry.toMangaLibraryItem(
    sourceName: String,
    sourceLanguage: String = "",
    downloadCount: Int = 0,
): MangaLibraryItem {
    val readCount = (totalCount - unreadOrUnseenCount).coerceAtLeast(0).toLong()
    val unread = unreadOrUnseenCount.coerceAtLeast(0).toLong()
    val isLocal = sourceId == 0L
    val manga = Manga.create().copy(
        id = id,
        source = sourceId,
        favoriteAt = if (favorite) dateAdded else dateAdded.takeIf { it > 0L },
        url = url,
        ogTitle = effectiveTitle,
        ogArtist = effectiveArtist,
        ogAuthor = effectiveAuthor,
        ogDescription = effectiveDescription,
        ogGenre = effectiveGenres,
        ogStatus = status.toLong(),
        thumbnailUrl = effectiveCoverUrl,
        notes = notes,
    )
    return MangaLibraryItem(
        libraryManga = LibraryManga(
            manga = manga,
            category = categoryIds.firstOrNull() ?: 0L,
            totalChapters = totalCount.toLong(),
            readCount = readCount,
            bookmarkCount = if (hasBookmarked) 1L else 0L,
            latestUpload = latestItemDate,
            chapterFetchedAt = lastUpdatedAt,
            lastRead = lastReadAt,
        ),
        downloadCount = downloadCount,
        unreadCount = unread,
        isLocal = isLocal,
        sourceName = sourceName,
        sourceLanguage = sourceLanguage,
        badges = MangaLibraryItem.Badges(
            downloadCount = downloadCount,
            unreadCount = unread,
            isLocal = isLocal,
            sourceLanguage = sourceLanguage,
        ),
    )
}

/**
 * Evaluates library search queries using Android's original [QueryNode] AST/lexer/parser
 * (`mihon.domain.library.model.search.*`) and `QueryNodeExtensions.matches`.
 */
internal fun filterLibraryEntriesByQuery(
    entries: List<MediaEntry>,
    query: String,
    sourceLanguageResolver: (MediaEntry) -> String = { "" },
    downloadCountResolver: (MediaEntry) -> Int = { 0 },
    sourceNameResolver: (MediaEntry) -> String,
): List<MediaEntry> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return entries
    val queryNode = QueryNode.from(trimmed)
    return entries.filter { entry ->
        val sourceName = sourceNameResolver(entry)
        val sourceLanguage = sourceLanguageResolver(entry)
        val dlCount = downloadCountResolver(entry)
        if (entry.mediaType == MediaType.ANIME) {
            queryNode.matches(entry.toAnimeLibraryItem(sourceName, sourceLanguage, dlCount))
        } else {
            queryNode.matches(entry.toMangaLibraryItem(sourceName, sourceLanguage, dlCount))
        }
    }
}
