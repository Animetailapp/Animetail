package mihon.feature.migration.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Stream
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.LocalLibrary
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.download.DownloadStatus
import com.animetail.desktop.download.DownloadTask
import com.animetail.desktop.download.DownloadedTitleSummary
import com.animetail.desktop.extensions.MigrationCandidate
import com.animetail.desktop.extensions.MigrationFlags
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.TorrentServerConfig
import com.animetail.desktop.player.TorrentStreamService
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.EmptyState
import com.animetail.desktop.ui.components.ItemCoverBook
import com.animetail.desktop.ui.components.LogoHeader
import com.animetail.desktop.ui.components.SwitchPreferenceWidget
import com.animetail.desktop.ui.components.TextPreferenceWidget
import com.animetail.desktop.ui.components.formatRelativeDateTime
import eu.kanade.presentation.more.ToolTopBar
import eu.kanade.presentation.more.computeFolderBytes
import eu.kanade.presentation.more.copyTextToClipboard
import eu.kanade.presentation.more.formatBytes
import eu.kanade.presentation.more.formatWatchDuration
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import mihon.feature.migration.list.components.MigrationEntryDialog
import mihon.feature.migration.list.components.MigrationExitDialog
import mihon.feature.migration.list.components.MigrationProgressDialog
import mihon.feature.migration.list.models.MigratingAnime
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Deselect
import mihon.icons.materialsymbols.rounded.Numbers

@Composable
fun AnimeMigrationListScreen(
    viewModel: AnimeMigrationListViewModel,
    onItemClick: (MediaEntry) -> Unit,
    onSearchManually: (MigratingAnime) -> Unit,
    onExit: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    var showExitDialog by remember { mutableStateOf(false) }
    var pendingBatchCopy by remember { mutableStateOf<Boolean?>(null) }

    AnimeMigrationListScreenContent(
        items = state.items,
        migrationComplete = state.isMigrationComplete,
        finishedCount = state.finishedCount,
        onItemClick = onItemClick,
        onSearchManually = onSearchManually,
        onSkip = viewModel::skipEntry,
        onMigrate = { id -> viewModel.migrateSingle(id, copy = false) },
        onCopy = { id -> viewModel.migrateSingle(id, copy = true) },
        onMigrateAll = { pendingBatchCopy = false },
        onCopyAll = { pendingBatchCopy = true },
        onNavigateUp = {
            if (state.isMigrationComplete || state.items.isEmpty()) {
                onExit()
            } else {
                showExitDialog = true
            }
        },
    )

    val batchCopy = pendingBatchCopy
    if (batchCopy != null) {
        val matchedCount = state.items.count { it.searchResult.value is MigratingAnime.SearchResult.Success }
        val skippedCount = (state.items.size - matchedCount).coerceAtLeast(0)
        MigrationEntryDialog(
            onDismissRequest = { pendingBatchCopy = null },
            copy = batchCopy,
            totalCount = matchedCount,
            skippedCount = skippedCount,
            onMigrate = {
                pendingBatchCopy = null
                viewModel.migrateAll(copy = batchCopy)
            },
        )
    }

    if (showExitDialog) {
        MigrationExitDialog(
            onDismissRequest = { showExitDialog = false },
            exitMigration = {
                showExitDialog = false
                viewModel.dispose()
                onExit()
            },
        )
    }

    if (state.isMigrating) {
        MigrationProgressDialog(
            progress = state.migrationProgress,
            exitMigration = {
                viewModel.dispose()
                onExit()
            },
        )
    }
}

private enum class MigrationStep {
    PICK_SOURCE_OR_ENTRIES,
    CONFIGURE_TARGETS,
    QUEUE,
}

private enum class QueueItemStatus {
    SEARCHING,
    MATCHED,
    NO_MATCH,
    MIGRATING,
    DONE,
    SKIPPED,
    ERROR,
}

private data class MigrationQueueEntryState(
    val entry: MediaEntry,
    val status: QueueItemStatus = QueueItemStatus.SEARCHING,
    val candidates: List<MigrationCandidate> = emptyList(),
    val selectedCandidateIndex: Int = 0,
    val errorText: String? = null,
) {
    val selectedCandidate: MigrationCandidate?
        get() = candidates.getOrNull(selectedCandidateIndex)
}

@Composable
fun MigrationScreen(appState: DesktopAppState, initialEntry: MediaEntry? = null) {
    val scope = rememberCoroutineScope()
    val dbVersion by appState.sqlDelight.changes.collectAsState()
    val allSources by appState.extensionManager.sources.collectAsState()
    val strings = LocalStrings.current

    var activeMediaType by remember(initialEntry?.id) {
        mutableStateOf(initialEntry?.mediaType ?: MediaType.ANIME)
    }
    var step by remember(initialEntry?.id) {
        mutableStateOf(
            if (initialEntry != null) MigrationStep.CONFIGURE_TARGETS else MigrationStep.PICK_SOURCE_OR_ENTRIES,
        )
    }
    var browseBySource by remember { mutableStateOf(true) }
    var activeSourceId by remember { mutableStateOf<Long?>(null) }
    var sortByCount by remember { mutableStateOf(true) }
    var sortAsc by remember { mutableStateOf(false) }
    var entryQuery by remember { mutableStateOf("") }

    var selectedEntryIds by remember(initialEntry?.id) {
        mutableStateOf(if (initialEntry != null) setOf(initialEntry.id) else emptySet())
    }
    var selectedTargetSourceIds by remember(initialEntry?.id, allSources.size) {
        mutableStateOf(
            if (initialEntry != null) {
                allSources
                    .filter { it.mediaType == initialEntry.mediaType && it.id != initialEntry.sourceId }
                    .mapTo(linkedSetOf()) { it.id }
            } else {
                emptySet()
            },
        )
    }
    var flags by remember { mutableStateOf(MigrationFlags()) }

    val queueStates = remember { mutableStateMapOf<Long, MigrationQueueEntryState>() }
    var queueOrder by remember { mutableStateOf<List<Long>>(emptyList()) }
    var batchRunning by remember { mutableStateOf(false) }
    var customSearchTarget by remember { mutableStateOf<MediaEntry?>(null) }

    val allLibraryOfType = remember(dbVersion, activeMediaType) {
        appState.sqlDelight.getLibraryEntries(activeMediaType, appState.extrasStore)
    }

    val sourceGroups = remember(allLibraryOfType, sortByCount, sortAsc) {
        val grouped = allLibraryOfType.groupBy { it.sourceId }.map { (sid, list) ->
            Triple(sid, appState.extensionManager.getSourceName(activeMediaType, sid), list.size)
        }
        val sorted = if (sortByCount) {
            grouped.sortedBy { it.third }
        } else {
            grouped.sortedBy { it.second.lowercase(Locale.ROOT) }
        }
        if (sortAsc) sorted else sorted.reversed()
    }

    val visiblePickEntries = remember(allLibraryOfType, activeSourceId, browseBySource, entryQuery) {
        val base = if (browseBySource && activeSourceId != null) {
            allLibraryOfType.filter { it.sourceId == activeSourceId }
        } else {
            allLibraryOfType
        }
        val q = entryQuery.trim()
        if (q.isEmpty()) base else base.filter { it.effectiveTitle.contains(q, ignoreCase = true) }
    }

    val selectedEntries = remember(initialEntry, allLibraryOfType, selectedEntryIds) {
        if (initialEntry != null && selectedEntryIds == setOf(initialEntry.id)) {
            listOf(initialEntry)
        } else {
            allLibraryOfType.filter { it.id in selectedEntryIds }
        }
    }

    val eligibleTargetSources = remember(allSources, activeMediaType, selectedEntries) {
        val singleOrigin = selectedEntries.map { it.sourceId }.distinct().singleOrNull()
        allSources.filter { it.mediaType == activeMediaType && it.id != singleOrigin }
    }

    fun startQueueSearch(entriesToQueue: List<MediaEntry>) {
        val targets = eligibleTargetSources.filter { it.id in selectedTargetSourceIds }
        queueStates.clear()
        queueOrder = entriesToQueue.map { it.id }
        entriesToQueue.forEach { entry ->
            queueStates[entry.id] = MigrationQueueEntryState(entry = entry, status = QueueItemStatus.SEARCHING)
        }
        step = MigrationStep.QUEUE

        scope.launch {
            val sem = Semaphore(3)
            entriesToQueue.map { entry ->
                async {
                    sem.withPermit {
                        val validTargets = targets.filter { it.id != entry.sourceId }
                        val found = runCatching {
                            appState.migrationService.searchCandidates(entry, validTargets)
                        }.getOrDefault(emptyList())
                        val cur = queueStates[entry.id] ?: return@withPermit
                        if (cur.status == QueueItemStatus.SEARCHING) {
                            queueStates[entry.id] = cur.copy(
                                candidates = found,
                                selectedCandidateIndex = 0,
                                status = if (found.isNotEmpty()) QueueItemStatus.MATCHED else QueueItemStatus.NO_MATCH,
                            )
                        }
                    }
                }
            }.awaitAll()
        }
    }

    suspend fun migrateOne(entryId: Long): MediaEntry? {
        val state = queueStates[entryId] ?: return null
        val cand = state.selectedCandidate ?: return null
        queueStates[entryId] = state.copy(status = QueueItemStatus.MIGRATING, errorText = null)
        return runCatching {
            appState.migrationService.migrate(state.entry, cand, flags)
        }.fold(
            onSuccess = { migrated ->
                queueStates[entryId] = state.copy(status = QueueItemStatus.DONE)
                migrated
            },
            onFailure = { err ->
                queueStates[entryId] = state.copy(
                    status = QueueItemStatus.ERROR,
                    errorText = err.message ?: "Error",
                )
                null
            },
        )
    }

    val listState = rememberLazyListState()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ToolTopBar(
                title = when (step) {
                    MigrationStep.PICK_SOURCE_OR_ENTRIES -> {
                        if (activeSourceId != null) {
                            appState.extensionManager.getSourceName(activeMediaType, activeSourceId!!)
                        } else {
                            stringRes("label_migration", "Migrate")
                        }
                    }

                    MigrationStep.CONFIGURE_TARGETS -> stringRes("desktop_mass_migration", "Mass migration")

                    MigrationStep.QUEUE -> "${stringRes("label_migration", "Migrate")} (${queueOrder.size})"
                },
                onBack = {
                    when {
                        step == MigrationStep.QUEUE -> step = MigrationStep.CONFIGURE_TARGETS

                        step == MigrationStep.CONFIGURE_TARGETS && initialEntry == null ->
                            step = MigrationStep.PICK_SOURCE_OR_ENTRIES

                        step == MigrationStep.PICK_SOURCE_OR_ENTRIES && activeSourceId != null -> {
                            activeSourceId = null
                            selectedEntryIds = emptySet()
                            entryQuery = ""
                        }

                        else -> appState.pop()
                    }
                },
                actions = {
                    if (step == MigrationStep.PICK_SOURCE_OR_ENTRIES &&
                        (!browseBySource || activeSourceId != null) &&
                        visiblePickEntries.isNotEmpty()
                    ) {
                        IconButton(
                            onClick = {
                                selectedEntryIds = selectedEntryIds + visiblePickEntries.map { it.id }
                            },
                        ) {
                            Icon(
                                Icons.Default.SelectAll,
                                contentDescription = stringRes("action_select_all", "Select all"),
                            )
                        }
                        if (selectedEntryIds.isNotEmpty()) {
                            IconButton(onClick = { selectedEntryIds = emptySet() }) {
                                Icon(
                                    MaterialSymbols.Rounded.Deselect,
                                    contentDescription = stringRes("desktop_clear", "Clear"),
                                )
                            }
                        }
                    } else if (step == MigrationStep.QUEUE) {
                        val readyIds = queueOrder.filter { id ->
                            val st = queueStates[id]
                            st != null && st.status == QueueItemStatus.MATCHED && st.selectedCandidate != null
                        }
                        if (readyIds.isNotEmpty()) {
                            Button(
                                enabled = !batchRunning,
                                onClick = {
                                    scope.launch {
                                        batchRunning = true
                                        var successCount = 0
                                        readyIds.forEach { id ->
                                            if (migrateOne(id) != null) successCount++
                                        }
                                        batchRunning = false
                                        appState.showMessage(
                                            "${strings.getOrDefault("action_migrate", "Migrated")}: $successCount",
                                        )
                                    }
                                },
                            ) {
                                Text(
                                    "${stringRes("action_migrate", "Migrate")} (${readyIds.size})",
                                )
                            }
                        }
                    }
                },
            )

            when (step) {
                MigrationStep.PICK_SOURCE_OR_ENTRIES -> {
                    if (activeSourceId == null) {
                        PrimaryTabRow(selectedTabIndex = if (activeMediaType == MediaType.ANIME) 0 else 1) {
                            Tab(
                                selected = activeMediaType == MediaType.ANIME,
                                onClick = {
                                    activeMediaType = MediaType.ANIME
                                    selectedEntryIds = emptySet()
                                },
                                text = { Text(stringRes("label_anime", "Anime")) },
                            )
                            Tab(
                                selected = activeMediaType == MediaType.MANGA,
                                onClick = {
                                    activeMediaType = MediaType.MANGA
                                    selectedEntryIds = emptySet()
                                },
                                text = { Text(stringRes("label_manga", "Manga")) },
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = browseBySource,
                                    onClick = {
                                        browseBySource = true
                                        selectedEntryIds = emptySet()
                                    },
                                    label = { Text(stringRes("label_sources", "Sources")) },
                                )
                                FilterChip(
                                    selected = !browseBySource,
                                    onClick = {
                                        browseBySource = false
                                        selectedEntryIds = emptySet()
                                    },
                                    label = { Text(stringRes("label_library", "Library")) },
                                )
                            }
                            if (browseBySource) {
                                Row {
                                    IconButton(onClick = { sortByCount = !sortByCount }) {
                                        Icon(
                                            imageVector = if (sortByCount) {
                                                MaterialSymbols.Rounded.Numbers
                                            } else {
                                                Icons.Default.SortByAlpha
                                            },
                                            contentDescription = stringRes("action_sort", "Sort"),
                                        )
                                    }
                                    IconButton(onClick = { sortAsc = !sortAsc }) {
                                        Icon(
                                            imageVector = if (sortAsc) {
                                                Icons.Default.ArrowUpward
                                            } else {
                                                Icons.Default.ArrowDownward
                                            },
                                            contentDescription = null,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (browseBySource && activeSourceId == null) {
                        if (sourceGroups.isEmpty()) {
                            EmptyState(
                                icon = Icons.Default.SwapHoriz,
                                title = stringRes("information_empty_library", "Empty library"),
                                subtitle = stringRes("desktop_select_source_migrate", "Select a source to migrate."),
                            )
                        } else {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(sourceGroups, key = { "src_${it.first}" }) { (sid, srcName, count) ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    activeSourceId = sid
                                                    selectedEntryIds = emptySet()
                                                    entryQuery = ""
                                                },
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = srcName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = "$count",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                Surface(
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    shape = RoundedCornerShape(10.dp),
                                                ) {
                                                    Text(
                                                        text = count.toString(),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(
                                                            horizontal = 10.dp,
                                                            vertical = 4.dp,
                                                        ),
                                                    )
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                Icon(Icons.Default.ChevronRight, contentDescription = null)
                                            }
                                        }
                                    }
                                }
                                DesktopVerticalScrollbar(listState)
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = entryQuery,
                                onValueChange = { entryQuery = it },
                                placeholder = { Text(stringRes("action_search_hint", "Search…")) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (visiblePickEntries.isEmpty()) {
                                EmptyState(
                                    icon = Icons.Default.SwapHoriz,
                                    title = stringRes("no_results_found", "No results found"),
                                )
                            } else {
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(bottom = 88.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        items(visiblePickEntries, key = { it.id }) { entry ->
                                            val checked = entry.id in selectedEntryIds
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (checked) {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainer
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        selectedEntryIds = if (checked) {
                                                            selectedEntryIds - entry.id
                                                        } else {
                                                            selectedEntryIds + entry.id
                                                        }
                                                    },
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                ) {
                                                    Checkbox(
                                                        checked = checked,
                                                        onCheckedChange = { isChk ->
                                                            selectedEntryIds = if (isChk) {
                                                                selectedEntryIds + entry.id
                                                            } else {
                                                                selectedEntryIds - entry.id
                                                            }
                                                        },
                                                    )
                                                    AsyncImage(
                                                        model = entry.effectiveCoverUrl,
                                                        contentDescription = entry.effectiveTitle,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(width = 42.dp, height = 60.dp)
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = entry.effectiveTitle,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        Text(
                                                            text = appState.resolveEntrySourceName(entry) +
                                                                " • ${entry.totalCount}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    DesktopVerticalScrollbar(listState)
                                }
                            }
                        }
                    }
                }

                MigrationStep.CONFIGURE_TARGETS -> {
                    val configScroll = rememberLazyListState()
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        LazyColumn(
                            state = configScroll,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = if (selectedEntries.size == 1) {
                                                selectedEntries.first().effectiveTitle
                                            } else {
                                                "${stringRes("desktop_mass_migration", "Mass migration")}: " +
                                                    "${selectedEntries.size}"
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = selectedEntries.take(4).joinToString(", ") { it.effectiveTitle } +
                                                if (selectedEntries.size > 4) " +${selectedEntries.size - 4}" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }

                            item {
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "${stringRes("label_sources", "Sources")} " +
                                                    "(${eligibleTargetSources.size})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                TextButton(
                                                    onClick = {
                                                        selectedTargetSourceIds = eligibleTargetSources
                                                            .mapTo(linkedSetOf()) { it.id }
                                                    },
                                                ) { Text(stringRes("all", "All")) }
                                                TextButton(onClick = { selectedTargetSourceIds = emptySet() }) {
                                                    Text(stringRes("none", "None"))
                                                }
                                            }
                                        }
                                        if (eligibleTargetSources.isEmpty()) {
                                            Text(
                                                text = stringRes("no_results_found", "No other sources available."),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        } else {
                                            eligibleTargetSources.forEach { src ->
                                                val checked = src.id in selectedTargetSourceIds
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            selectedTargetSourceIds = if (checked) {
                                                                selectedTargetSourceIds - src.id
                                                            } else {
                                                                selectedTargetSourceIds + src.id
                                                            }
                                                        },
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Checkbox(
                                                        checked = checked,
                                                        onCheckedChange = { isChecked ->
                                                            selectedTargetSourceIds = if (isChecked) {
                                                                selectedTargetSourceIds + src.id
                                                            } else {
                                                                selectedTargetSourceIds - src.id
                                                            }
                                                        },
                                                    )
                                                    Text(
                                                        text = "${src.name} (${src.lang.uppercase(Locale.ROOT)})",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = stringRes("migration_dialog_what_to_include", "Data to include"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        MigrationFlagRow(
                                            label = if (activeMediaType == MediaType.ANIME) {
                                                stringRes("episodes", "Episodes progress")
                                            } else {
                                                stringRes("chapters", "Chapters progress")
                                            },
                                            checked = flags.copyProgress,
                                            onCheckedChange = { flags = flags.copy(copyProgress = it) },
                                        )
                                        MigrationFlagRow(
                                            label = stringRes("categories", "Categories"),
                                            checked = flags.copyCategories,
                                            onCheckedChange = { flags = flags.copy(copyCategories = it) },
                                        )
                                        MigrationFlagRow(
                                            label = stringRes("custom_cover", "Custom cover"),
                                            checked = flags.copyCustomCover,
                                            onCheckedChange = { flags = flags.copy(copyCustomCover = it) },
                                        )
                                        MigrationFlagRow(
                                            label = stringRes("action_edit_notes", "Notes"),
                                            checked = flags.copyNotes,
                                            onCheckedChange = { flags = flags.copy(copyNotes = it) },
                                        )
                                        MigrationFlagRow(
                                            label = stringRes("action_delete", "Remove original from library"),
                                            checked = flags.removeOriginal,
                                            onCheckedChange = { flags = flags.copy(removeOriginal = it) },
                                        )
                                    }
                                }
                            }

                            item {
                                Button(
                                    enabled = selectedEntries.isNotEmpty() && selectedTargetSourceIds.isNotEmpty(),
                                    onClick = { startQueueSearch(selectedEntries) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Icon(
                                        Icons.Default.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "${stringRes("desktop_start_migration", "Start migration")} " +
                                            "(${selectedEntries.size})",
                                    )
                                }
                            }
                        }
                        DesktopVerticalScrollbar(configScroll)
                    }
                }

                MigrationStep.QUEUE -> {
                    val queueList = rememberLazyListState()
                    val searchedCount = queueOrder.count { id ->
                        val st = queueStates[id]?.status
                        st != null && st != QueueItemStatus.SEARCHING
                    }
                    val totalQueue = queueOrder.size.coerceAtLeast(1)

                    if (searchedCount < queueOrder.size) {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringRes("loading", "Searching…"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "$searchedCount / ${queueOrder.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { searchedCount.toFloat() / totalQueue.toFloat() },
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        LazyColumn(
                            state = queueList,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(queueOrder, key = { "q_$it" }) { entryId ->
                                val itemState = queueStates[entryId] ?: return@items
                                MigrationQueueCard(
                                    appState = appState,
                                    itemState = itemState,
                                    batchRunning = batchRunning,
                                    onSelectCandidate = { idx ->
                                        queueStates[entryId] = itemState.copy(selectedCandidateIndex = idx)
                                    },
                                    onCustomSearch = { customSearchTarget = itemState.entry },
                                    onToggleSkip = {
                                        val nextStatus = if (itemState.status == QueueItemStatus.SKIPPED) {
                                            if (itemState.candidates.isNotEmpty()) {
                                                QueueItemStatus.MATCHED
                                            } else {
                                                QueueItemStatus.NO_MATCH
                                            }
                                        } else {
                                            QueueItemStatus.SKIPPED
                                        }
                                        queueStates[entryId] = itemState.copy(status = nextStatus)
                                    },
                                    onMigrateSingle = {
                                        scope.launch {
                                            val migrated = migrateOne(entryId)
                                            if (migrated != null) {
                                                val candName = itemState.selectedCandidate?.source?.name.orEmpty()
                                                appState.showMessage(
                                                    "${strings.getOrDefault("action_migrate", "Migrated")}: $candName",
                                                )
                                                if (queueOrder.size == 1 && initialEntry != null) {
                                                    appState.pop()
                                                    appState.push(DesktopRoute.Detail(migrated))
                                                }
                                            }
                                        }
                                    },
                                )
                            }
                        }
                        DesktopVerticalScrollbar(queueList)
                    }
                }
            }
        }

        if (step == MigrationStep.PICK_SOURCE_OR_ENTRIES && selectedEntryIds.isNotEmpty()) {
            ExtendedFloatingActionButton(
                onClick = {
                    val singleOrigin = selectedEntries.map { it.sourceId }.distinct().singleOrNull()
                    selectedTargetSourceIds = allSources
                        .filter { it.mediaType == activeMediaType && it.id != singleOrigin }
                        .mapTo(linkedSetOf()) { it.id }
                    step = MigrationStep.CONFIGURE_TARGETS
                },
                icon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null) },
                text = { Text("${stringRes("action_migrate", "Migrate")} (${selectedEntryIds.size})") },
                modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
            )
        }
    }

    customSearchTarget?.let { targetEntry ->
        var customQuery by remember(targetEntry.id) { mutableStateOf(targetEntry.effectiveTitle) }
        AlertDialog(
            onDismissRequest = { customSearchTarget = null },
            title = { Text(stringRes("action_search", "Search")) },
            text = {
                OutlinedTextField(
                    value = customQuery,
                    onValueChange = { customQuery = it },
                    label = { Text(targetEntry.effectiveTitle) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            dismissButton = {
                TextButton(onClick = { customSearchTarget = null }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                Button(
                    enabled = customQuery.isNotBlank(),
                    onClick = {
                        val q = customQuery.trim()
                        customSearchTarget = null
                        val targets = eligibleTargetSources.filter {
                            it.id in selectedTargetSourceIds && it.id != targetEntry.sourceId
                        }
                        val prev = queueStates[targetEntry.id] ?: MigrationQueueEntryState(targetEntry)
                        queueStates[targetEntry.id] = prev.copy(status = QueueItemStatus.SEARCHING, errorText = null)
                        scope.launch {
                            val probe = targetEntry.copy(customTitle = q, title = q)
                            val found = runCatching {
                                appState.migrationService.searchCandidates(probe, targets)
                            }.getOrDefault(emptyList())
                            queueStates[targetEntry.id] = prev.copy(
                                candidates = found,
                                selectedCandidateIndex = 0,
                                status = if (found.isNotEmpty()) QueueItemStatus.MATCHED else QueueItemStatus.NO_MATCH,
                            )
                        }
                    },
                ) { Text(stringRes("action_search", "Search")) }
            },
        )
    }
}

@Composable
private fun MigrationQueueCard(
    appState: DesktopAppState,
    itemState: MigrationQueueEntryState,
    batchRunning: Boolean,
    onSelectCandidate: (Int) -> Unit,
    onCustomSearch: () -> Unit,
    onToggleSkip: () -> Unit,
    onMigrateSingle: () -> Unit,
) {
    var showCandidateMenu by remember { mutableStateOf(false) }
    val entry = itemState.entry
    val candidate = itemState.selectedCandidate

    val badgeColor = when (itemState.status) {
        QueueItemStatus.DONE -> Color(0xFF4CAF50)
        QueueItemStatus.MATCHED -> MaterialTheme.colorScheme.primary
        QueueItemStatus.ERROR -> MaterialTheme.colorScheme.error
        QueueItemStatus.NO_MATCH -> MaterialTheme.colorScheme.outline
        QueueItemStatus.SKIPPED -> MaterialTheme.colorScheme.secondary
        QueueItemStatus.SEARCHING, QueueItemStatus.MIGRATING -> MaterialTheme.colorScheme.tertiary
    }
    val statusLabel = when (itemState.status) {
        QueueItemStatus.SEARCHING -> stringRes("loading", "Searching…")
        QueueItemStatus.MATCHED -> "${itemState.candidates.size} match(es)"
        QueueItemStatus.NO_MATCH -> stringRes("no_results_found", "No match")
        QueueItemStatus.MIGRATING -> stringRes("loading", "Migrating…")
        QueueItemStatus.DONE -> stringRes("completed", "Done")
        QueueItemStatus.SKIPPED -> stringRes("action_cancel", "Skipped")
        QueueItemStatus.ERROR -> itemState.errorText ?: stringRes("unknown_error", "Error")
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsyncImage(
                    model = entry.effectiveCoverUrl,
                    contentDescription = entry.effectiveTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 44.dp, height = 62.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.effectiveTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${appState.resolveEntrySourceName(entry)} • ${entry.totalCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = statusLabel,
                        color = badgeColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (itemState.status == QueueItemStatus.SEARCHING || itemState.status == QueueItemStatus.MIGRATING) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (candidate != null && itemState.status != QueueItemStatus.SKIPPED) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AsyncImage(
                            model = candidate.entry.effectiveCoverUrl,
                            contentDescription = candidate.entry.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 36.dp, height = 52.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = candidate.entry.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${candidate.source.name} • ${candidate.itemCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (itemState.candidates.size > 1 && itemState.status == QueueItemStatus.MATCHED) {
                            Box {
                                OutlinedButton(onClick = { showCandidateMenu = true }) {
                                    Text(
                                        "${itemState.selectedCandidateIndex + 1}/${itemState.candidates.size}",
                                    )
                                }
                                DropdownMenu(
                                    expanded = showCandidateMenu,
                                    onDismissRequest = { showCandidateMenu = false },
                                ) {
                                    itemState.candidates.forEachIndexed { idx, opt ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "${opt.source.name}: ${opt.entry.title} (${opt.itemCount})",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            },
                                            onClick = {
                                                showCandidateMenu = false
                                                onSelectCandidate(idx)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (itemState.status != QueueItemStatus.DONE && itemState.status != QueueItemStatus.MIGRATING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(enabled = !batchRunning, onClick = onCustomSearch) {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringRes("action_search", "Search"))
                    }
                    TextButton(enabled = !batchRunning, onClick = onToggleSkip) {
                        Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (itemState.status == QueueItemStatus.SKIPPED) {
                                stringRes("desktop_action_undo", "Undo")
                            } else {
                                stringRes("action_cancel", "Skip")
                            },
                        )
                    }
                    if (candidate != null && itemState.status != QueueItemStatus.SKIPPED) {
                        Spacer(Modifier.width(6.dp))
                        Button(
                            enabled = !batchRunning && itemState.status != QueueItemStatus.SEARCHING,
                            onClick = onMigrateSingle,
                        ) {
                            Text(stringRes("action_migrate", "Migrate"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MigrationFlagRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}
