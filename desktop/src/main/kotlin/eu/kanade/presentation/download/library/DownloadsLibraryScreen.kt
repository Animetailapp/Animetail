package eu.kanade.presentation.download.library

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
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Numbers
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.util.Locale

import eu.kanade.presentation.more.ToolTopBar
import eu.kanade.presentation.more.formatBytes
import eu.kanade.presentation.more.formatWatchDuration
import eu.kanade.presentation.more.computeFolderBytes
import eu.kanade.presentation.more.copyTextToClipboard

@Composable
fun DownloadQueueScreen(appState: DesktopAppState) {
    val queue by appState.downloadManager.queue.collectAsState()
    val isPaused by appState.downloadManager.isPaused.collectAsState()
    val strings = LocalStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val queueListState = rememberLazyListState()
    val issuesListState = rememberLazyListState()

    val failedTasks = remember(queue) {
        queue.filter { it.status == DownloadStatus.ERROR }
    }
    val totalProgress = remember(queue) {
        val active = queue.filter { it.status != DownloadStatus.COMPLETED }
        if (active.isEmpty()) 0f else active.map { it.progress.coerceIn(0f, 1f) }.average().toFloat()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ToolTopBar(
            title = stringRes("label_download_queue", "Download queue"),
            onBack = { appState.pop() },
            actions = {
                if (selectedTab == 0 && queue.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = {
                            if (isPaused) {
                                appState.downloadManager.resume()
                            } else {
                                appState.downloadManager.pause()
                            }
                        },
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isPaused) {
                                stringRes("action_resume", "Resume")
                            } else {
                                stringRes("action_pause", "Pause")
                            },
                        )
                    }
                    IconButton(onClick = { appState.downloadManager.clearQueue() }) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = stringRes("action_cancel_all", "Cancel all"),
                        )
                    }
                } else if (selectedTab == 1 && failedTasks.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = {
                            failedTasks.forEach { appState.downloadManager.retryTask(it.id) }
                            appState.showMessage(strings.getOrDefault("desktop_retry_all", "Retry all"))
                        },
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringRes("desktop_retry_all", "Retry all"))
                    }
                    IconButton(
                        onClick = {
                            val text = failedTasks.joinToString("\n") { t ->
                                "${t.entryTitle} — ${t.itemName}: ${t.errorMessage ?: "Unknown error"}"
                            }
                            copyTextToClipboard(text)
                            appState.showMessage(strings.getOrDefault("action_copy_to_clipboard", "Copied"))
                        },
                    ) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = stringRes("desktop_copy_error", "Copy error"),
                        )
                    }
                }
            },
        )

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("${stringRes("label_download_queue", "Download queue")} (${queue.size})") },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(stringRes("desktop_download_issues", "Download issues"))
                        if (failedTasks.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    text = failedTasks.size.toString(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                },
            )
        }

        if (selectedTab == 0 && queue.isEmpty()) {
            val animeVm = remember { appState.createAnimeDownloadQueueViewModel() }
            val mangaVm = remember { appState.createMangaDownloadQueueViewModel() }
            eu.kanade.tachiyomi.ui.download.DownloadsTab(
                animeContent = {
                    eu.kanade.tachiyomi.ui.download.anime.AnimeDownloadQueueScreen(viewModel = animeVm)
                },
                mangaContent = {
                    eu.kanade.tachiyomi.ui.download.manga.MangaDownloadQueueScreen(viewModel = mangaVm)
                },
            )
            return
        }
        if (selectedTab == 1 && failedTasks.isEmpty()) {
            eu.kanade.tachiyomi.ui.download.anime.AnimeDownloadIssuesScreen(
                issueLog = appState.animeDownloadManager.issueLog,
            )
            return
        }
        if (selectedTab == 0) {
            if (queue.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (isPaused) {
                                stringRes("action_pause", "Paused")
                            } else {
                                stringRes("ext_downloading", "Downloading")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${(totalProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { totalProgress },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                    )
                }
            }

            if (queue.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.Download,
                    title = stringRes("information_no_downloads", "No downloads"),
                    subtitle = stringRes("desktop_download_queue_empty", "Queued episodes and chapters will appear here."),
                )
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = queueListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(queue, key = { it.id }) { task ->
                            DownloadQueueItemCard(appState = appState, task = task)
                        }
                    }
                    DesktopVerticalScrollbar(queueListState)
                }
            }
        } else {
            if (failedTasks.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.CheckCircle,
                    title = stringRes("desktop_no_download_issues", "No failed downloads"),
                    subtitle = stringRes("empty_screen", "Everything is clear."),
                )
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = issuesListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(failedTasks, key = { "err_${it.id}" }) { task ->
                            val errorMsg = task.errorMessage?.takeIf { it.isNotBlank() }
                                ?: stringRes("unknown_error", "Unknown error")
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = task.entryTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = task.itemName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        IconButton(onClick = { appState.downloadManager.cancelTask(task.id) }) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = stringRes("action_cancel", "Cancel"),
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = errorMsg,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                            ),
                                            color = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.padding(10.dp),
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { appState.downloadManager.retryTask(task.id) }) {
                                            Icon(
                                                Icons.Default.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringRes("desktop_retry", "Retry"))
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                copyTextToClipboard("${task.entryTitle} — ${task.itemName}: $errorMsg")
                                                appState.showMessage(
                                                    strings.getOrDefault("action_copy_to_clipboard", "Copied"),
                                                )
                                            },
                                        ) {
                                            Icon(
                                                Icons.Default.ContentCopy,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringRes("desktop_copy_error", "Copy error"))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    DesktopVerticalScrollbar(issuesListState)
                }
            }
        }
    }
}

@Composable
internal fun DownloadQueueItemCard(
    appState: DesktopAppState,
    task: DownloadTask,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.entryTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = task.itemName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (task.status == DownloadStatus.ERROR) {
                        IconButton(onClick = { appState.downloadManager.retryTask(task.id) }) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = stringRes("desktop_retry", "Retry"),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    if (task.status != DownloadStatus.COMPLETED &&
                        task.status != DownloadStatus.DOWNLOADING
                    ) {
                        IconButton(onClick = { appState.downloadManager.moveToTop(task.id) }) {
                            Icon(
                                Icons.Default.VerticalAlignTop,
                                contentDescription = stringRes("action_move_to_top", "Move to top"),
                            )
                        }
                    }
                    IconButton(onClick = { appState.downloadManager.cancelTask(task.id) }) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringRes("action_cancel", "Cancel"),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            LinearProgressIndicator(
                progress = { task.progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val statusText = when (task.status) {
                    DownloadStatus.QUEUED -> stringRes("download_notifier_downloader_title", "Queued")
                    DownloadStatus.DOWNLOADING -> stringRes("ext_downloading", "Downloading…")
                    DownloadStatus.PAUSED -> stringRes("action_pause", "Paused")
                    DownloadStatus.COMPLETED -> stringRes("completed", "Completed")
                    DownloadStatus.ERROR -> task.errorMessage ?: stringRes("unknown_error", "Error")
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (task.status == DownloadStatus.ERROR) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                val sizeLabel = if (task.totalBytes > 0L) {
                    "${formatBytes(task.bytesDownloaded)} / ${formatBytes(task.totalBytes)}"
                } else {
                    "${(task.progress * 100).toInt()}%"
                }
                Text(
                    text = sizeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

internal enum class DownloadSortMode {
    NUMBER,
    TITLE,
    SIZE,
}

internal data class DownloadedSourceGroup(
    val sourceId: Long,
    val sourceName: String,
    val mediaType: MediaType,
    val titles: List<DownloadedTitleSummary>,
    val totalItems: Int,
    val totalBytes: Long,
)

internal data class DownloadedItemRow(
    val id: Long,
    val name: String,
    val number: Double,
    val sourceOrder: Long,
    val sizeBytes: Long,
    val file: java.io.File,
)

/**
 * Full 3-level Android Downloads Library parity:
 * Level 1: Sources / Catalog (with Anime/Manga tabs, counts, disk size per source)
 * Level 2: Titles (filter/sort, batch delete, disk size per title)
 * Level 3: Episodes / Chapters (offline play/read, filter/sort, batch delete, disk size per item)
 */
@Composable
fun DownloadsLibraryScreen(appState: DesktopAppState) {
    val dbVersion by appState.db.changes.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    val showFileSize = settings.showDownloadedEpisodeFileSize
    var refreshTick by remember { mutableIntStateOf(0) }
    var activeType by remember { mutableStateOf(MediaType.ANIME) }
    // Null sourceId = Level 1 (Sources), -1L = All Titles in Level 2, >0L or 0L = specific source
    var selectedSourceId by remember { mutableStateOf<Long?>(null) }
    var selectedEntry by remember { mutableStateOf<MediaEntry?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(DownloadSortMode.TITLE) }
    var sortAsc by remember { mutableStateOf(true) }
    var selectedTitleIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedItemIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingBatchDeleteTitles by remember { mutableStateOf<List<DownloadedTitleSummary>?>(null) }
    var pendingBatchDeleteItems by remember { mutableStateOf<List<DownloadedItemRow>?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val itemsListState = rememberLazyListState()
    val strings = LocalStrings.current

    val allTitles = remember(dbVersion, refreshTick) {
        appState.downloadManager.getDownloadedTitles()
    }
    val totalBytes = remember(dbVersion, refreshTick) {
        appState.downloadManager.totalDownloadStorageBytes()
    }
    val titlesOfType = remember(allTitles, activeType) {
        allTitles.filter { it.entry.mediaType == activeType }
    }
    val sourceGroups = remember(titlesOfType) {
        titlesOfType.groupBy { it.entry.sourceId }.map { (sid, list) ->
            DownloadedSourceGroup(
                sourceId = sid,
                sourceName = appState.extensionManager.getSourceName(activeType, sid),
                mediaType = activeType,
                titles = list,
                totalItems = list.sumOf { it.downloadedCount },
                totalBytes = list.sumOf { it.totalSizeBytes },
            )
        }.sortedByDescending { it.totalBytes }
    }

    val visibleTitles = remember(titlesOfType, selectedSourceId, searchQuery, sortMode, sortAsc) {
        val base = when (selectedSourceId) {
            null, -1L -> titlesOfType
            else -> titlesOfType.filter { it.entry.sourceId == selectedSourceId }
        }
        val q = searchQuery.trim()
        val filtered = if (q.isEmpty()) base else base.filter { it.entry.effectiveTitle.contains(q, ignoreCase = true) }
        val sorted = when (sortMode) {
            DownloadSortMode.NUMBER -> filtered.sortedBy { it.downloadedCount }
            DownloadSortMode.SIZE -> filtered.sortedBy { it.totalSizeBytes }
            DownloadSortMode.TITLE -> filtered.sortedBy { it.entry.effectiveTitle.lowercase(Locale.ROOT) }
        }
        if (sortAsc) sorted else sorted.reversed()
    }

    val activeTitleEntry = selectedEntry
    val allEpisodesForTitle = remember(activeTitleEntry, dbVersion, refreshTick) {
        if (activeTitleEntry?.mediaType == MediaType.ANIME) {
            appState.db.getEpisodes(activeTitleEntry.id)
        } else {
            emptyList()
        }
    }
    val allChaptersForTitle = remember(activeTitleEntry, dbVersion, refreshTick) {
        if (activeTitleEntry?.mediaType == MediaType.MANGA) {
            appState.db.getChapters(activeTitleEntry.id)
        } else {
            emptyList()
        }
    }

    val downloadedItemsForTitle = remember(
        activeTitleEntry,
        allEpisodesForTitle,
        allChaptersForTitle,
        searchQuery,
        sortMode,
        sortAsc,
    ) {
        if (activeTitleEntry == null) return@remember emptyList()
        val raw = if (activeTitleEntry.mediaType == MediaType.ANIME) {
            allEpisodesForTitle.mapNotNull { ep ->
                val f = appState.downloadManager.getDownloadedEpisodeFile(activeTitleEntry, ep) ?: return@mapNotNull null
                DownloadedItemRow(
                    id = ep.id,
                    name = ep.name,
                    number = ep.episodeNumber,
                    sourceOrder = ep.sourceOrder,
                    sizeBytes = computeFolderBytes(f),
                    file = f,
                )
            }
        } else {
            allChaptersForTitle.mapNotNull { ch ->
                val f = appState.downloadManager.getDownloadedChapterPath(activeTitleEntry, ch) ?: return@mapNotNull null
                DownloadedItemRow(
                    id = ch.id,
                    name = ch.name,
                    number = ch.chapterNumber,
                    sourceOrder = ch.sourceOrder,
                    sizeBytes = computeFolderBytes(f),
                    file = f,
                )
            }
        }
        val q = searchQuery.trim()
        val filtered = if (q.isEmpty()) raw else raw.filter { it.name.contains(q, ignoreCase = true) }
        val sorted = when (sortMode) {
            DownloadSortMode.SIZE -> filtered.sortedBy { it.sizeBytes }
            DownloadSortMode.TITLE -> filtered.sortedBy { it.name.lowercase(Locale.ROOT) }
            DownloadSortMode.NUMBER -> filtered.sortedWith(
                compareBy<DownloadedItemRow> { if (it.number >= 0.0) it.number else Double.MAX_VALUE }
                    .thenBy { it.sourceOrder },
            )
        }
        if (sortAsc) sorted else sorted.reversed()
    }

    val level = when {
        activeTitleEntry != null -> 3
        selectedSourceId != null -> 2
        else -> 1
    }

    val topTitle = when (level) {
        3 -> activeTitleEntry!!.effectiveTitle
        2 -> if (selectedSourceId == -1L) {
            stringRes("label_all", "All")
        } else {
            appState.extensionManager.getSourceName(activeType, selectedSourceId!!)
        }
        else -> stringRes("label_downloaded", "Downloads")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ToolTopBar(
            title = topTitle,
            onBack = {
                when (level) {
                    3 -> {
                        selectedEntry = null
                        selectedItemIds = emptySet()
                        searchQuery = ""
                    }
                    2 -> {
                        selectedSourceId = null
                        selectedTitleIds = emptySet()
                        searchQuery = ""
                    }
                    else -> appState.pop()
                }
            },
            actions = {
                if (level >= 2) {
                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(Icons.Default.SortByAlpha, contentDescription = stringRes("action_sort", "Sort"))
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringRes("desktop_sort_number", "By number")) },
                                onClick = {
                                    sortMode = DownloadSortMode.NUMBER
                                    showSortMenu = false
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringRes("desktop_sort_alphabet", "Alphabetical")) },
                                onClick = {
                                    sortMode = DownloadSortMode.TITLE
                                    showSortMenu = false
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringRes("label_storage", "Size")) },
                                onClick = {
                                    sortMode = DownloadSortMode.SIZE
                                    showSortMenu = false
                                },
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (sortAsc) {
                                            stringRes("action_asc", "Ascending")
                                        } else {
                                            stringRes("action_desc", "Descending")
                                        },
                                    )
                                },
                                onClick = {
                                    sortAsc = !sortAsc
                                    showSortMenu = false
                                },
                            )
                        }
                    }
                }
                if (level == 2 && selectedTitleIds.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            pendingBatchDeleteTitles = visibleTitles.filter { it.entry.id in selectedTitleIds }
                        },
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = stringRes("desktop_dl_delete_selected", "Delete selected"),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                } else if (level == 3 && selectedItemIds.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            pendingBatchDeleteItems = downloadedItemsForTitle.filter { it.id in selectedItemIds }
                        },
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = stringRes("desktop_dl_delete_selected", "Delete selected"),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                } else if (level == 3 && activeTitleEntry != null) {
                    IconButton(onClick = { appState.push(DesktopRoute.Detail(activeTitleEntry)) }) {
                        Icon(Icons.Default.Info, contentDescription = stringRes("title", "Open details"))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = formatBytes(
                            when (level) {
                                3 -> downloadedItemsForTitle.sumOf { it.sizeBytes }
                                2 -> visibleTitles.sumOf { it.totalSizeBytes }
                                else -> totalBytes
                            },
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            },
        )

        if (level == 1) {
            PrimaryTabRow(selectedTabIndex = if (activeType == MediaType.ANIME) 0 else 1) {
                Tab(
                    selected = activeType == MediaType.ANIME,
                    onClick = { activeType = MediaType.ANIME },
                    text = {
                        Text(
                            "${stringRes("label_anime", "Anime")} " +
                                "(${allTitles.count { it.entry.mediaType == MediaType.ANIME }})",
                        )
                    },
                )
                Tab(
                    selected = activeType == MediaType.MANGA,
                    onClick = { activeType = MediaType.MANGA },
                    text = {
                        Text(
                            "${stringRes("label_manga", "Manga")} " +
                                "(${allTitles.count { it.entry.mediaType == MediaType.MANGA }})",
                        )
                    },
                )
            }

            if (sourceGroups.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.DownloadForOffline,
                    title = stringRes("information_no_downloads", "No downloads"),
                    subtitle = stringRes("empty_screen", "Downloaded titles will appear here."),
                )
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item(key = "all_titles_card") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedSourceId = -1L
                                        sortMode = DownloadSortMode.TITLE
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        Icons.Default.DownloadForOffline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${stringRes("label_all", "All")} (${titlesOfType.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "${titlesOfType.sumOf { it.downloadedCount }} • " +
                                                formatBytes(titlesOfType.sumOf { it.totalSizeBytes }),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Icon(Icons.Default.ChevronRight, contentDescription = null)
                                }
                            }
                        }

                        items(sourceGroups, key = { "${it.mediaType}_${it.sourceId}" }) { group ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedSourceId = group.sourceId
                                        sortMode = DownloadSortMode.TITLE
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = group.sourceName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${group.titles.size} • ${group.totalItems}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        text = formatBytes(group.totalBytes),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Icon(
                                        Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    DesktopVerticalScrollbar(listState)
                }
            }
        } else if (level == 2) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringRes("action_filter", "Filter…")) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f),
                )
                if (visibleTitles.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            selectedTitleIds = if (selectedTitleIds.size == visibleTitles.size) {
                                emptySet()
                            } else {
                                visibleTitles.mapTo(linkedSetOf()) { it.entry.id }
                            }
                        },
                    ) {
                        Text(
                            if (selectedTitleIds.size == visibleTitles.size) {
                                stringRes("desktop_clear", "Clear")
                            } else {
                                stringRes("desktop_dl_select_all", "Select all")
                            },
                        )
                    }
                }
            }

            if (visibleTitles.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.DownloadForOffline,
                    title = stringRes("information_no_downloads", "No downloads"),
                    subtitle = stringRes("no_results_found", "No matching titles."),
                )
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        contentPadding = PaddingValues(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(visibleTitles, key = { it.entry.id }) { summary ->
                            val isSelected = summary.entry.id in selectedTitleIds
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (selectedTitleIds.isNotEmpty()) {
                                            selectedTitleIds = if (isSelected) {
                                                selectedTitleIds - summary.entry.id
                                            } else {
                                                selectedTitleIds + summary.entry.id
                                            }
                                        } else {
                                            selectedEntry = summary.entry
                                            sortMode = DownloadSortMode.NUMBER
                                            sortAsc = true
                                            searchQuery = ""
                                        }
                                    },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.7f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                ) {
                                    AsyncImage(
                                        model = summary.entry.effectiveCoverUrl,
                                        contentDescription = summary.entry.effectiveTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .align(Alignment.BottomCenter)
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)),
                                                ),
                                            ),
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                                    ) {
                                        Text(
                                            text = "${summary.downloadedCount}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            selectedTitleIds = if (checked) {
                                                selectedTitleIds + summary.entry.id
                                            } else {
                                                selectedTitleIds - summary.entry.id
                                            }
                                        },
                                        modifier = Modifier.align(Alignment.TopEnd).padding(2.dp),
                                    )
                                    if (showFileSize) {
                                        Text(
                                            text = formatBytes(summary.totalSizeBytes),
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = summary.entry.effectiveTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    DesktopVerticalScrollbar(gridState)
                }
            }
        } else if (activeTitleEntry != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringRes("action_filter", "Filter…")) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f),
                )
                if (downloadedItemsForTitle.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            selectedItemIds = if (selectedItemIds.size == downloadedItemsForTitle.size) {
                                emptySet()
                            } else {
                                downloadedItemsForTitle.mapTo(linkedSetOf()) { it.id }
                            }
                        },
                    ) {
                        Text(
                            if (selectedItemIds.size == downloadedItemsForTitle.size) {
                                stringRes("desktop_clear", "Clear")
                            } else {
                                stringRes("desktop_dl_select_all", "Select all")
                            },
                        )
                    }
                }
            }

            if (downloadedItemsForTitle.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.DownloadForOffline,
                    title = stringRes("information_no_downloads", "No downloads"),
                    subtitle = stringRes("empty_screen", "All downloaded items deleted."),
                )
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = itemsListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(downloadedItemsForTitle, key = { it.id }) { row ->
                            val isSelected = row.id in selectedItemIds
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (activeTitleEntry.mediaType == MediaType.ANIME) {
                                            val ep = allEpisodesForTitle.firstOrNull { it.id == row.id }
                                            if (ep != null) {
                                                appState.openPlayer(activeTitleEntry, ep, allEpisodesForTitle)
                                            }
                                        } else {
                                            val ch = allChaptersForTitle.firstOrNull { it.id == row.id }
                                            if (ch != null) {
                                                appState.push(
                                                    DesktopRoute.Reader(activeTitleEntry, ch, allChaptersForTitle),
                                                )
                                            }
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            selectedItemIds = if (checked) {
                                                selectedItemIds + row.id
                                            } else {
                                                selectedItemIds - row.id
                                            }
                                        },
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = row.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (showFileSize) {
                                                "${row.file.extension.uppercase(Locale.ROOT).ifBlank { "DIR" }} • " +
                                                    formatBytes(row.sizeBytes)
                                            } else {
                                                row.file.extension.uppercase(Locale.ROOT).ifBlank { "DIR" }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            if (activeTitleEntry.mediaType == MediaType.ANIME) {
                                                val ep = allEpisodesForTitle.firstOrNull { it.id == row.id }
                                                if (ep != null) {
                                                    appState.openPlayer(activeTitleEntry, ep, allEpisodesForTitle)
                                                }
                                            } else {
                                                val ch = allChaptersForTitle.firstOrNull { it.id == row.id }
                                                if (ch != null) {
                                                    appState.push(
                                                        DesktopRoute.Reader(activeTitleEntry, ch, allChaptersForTitle),
                                                    )
                                                }
                                            }
                                        },
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (activeTitleEntry.mediaType == MediaType.ANIME) {
                                                stringRes("desktop_dl_play_offline", "Play")
                                            } else {
                                                stringRes("desktop_dl_read_offline", "Read")
                                            },
                                        )
                                    }
                                    IconButton(onClick = { pendingBatchDeleteItems = listOf(row) }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = stringRes("action_delete", "Delete"),
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    DesktopVerticalScrollbar(itemsListState)
                }
            }
        }
    }

    pendingBatchDeleteTitles?.let { targets ->
        val totalFreed = targets.sumOf { it.totalSizeBytes }
        AlertDialog(
            onDismissRequest = { pendingBatchDeleteTitles = null },
            title = { Text(stringRes("delete_downloaded", "Delete downloaded"), fontWeight = FontWeight.Bold) },
            text = {
                Text("${targets.size} • ${formatBytes(totalFreed)}")
            },
            dismissButton = {
                TextButton(onClick = { pendingBatchDeleteTitles = null }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        var freed = 0L
                        targets.forEach { freed += appState.downloadManager.deleteAllDownloadsForEntry(it.entry) }
                        pendingBatchDeleteTitles = null
                        selectedTitleIds = emptySet()
                        refreshTick++
                        appState.showMessage(
                            "${strings.getOrDefault("action_delete", "Deleted")}: ${formatBytes(freed)}",
                        )
                    },
                ) {
                    Text(
                        stringRes("action_delete", "Delete"),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
        )
    }

    pendingBatchDeleteItems?.let { itemsToDelete ->
        val entry = activeTitleEntry ?: return@let
        val totalFreed = itemsToDelete.sumOf { it.sizeBytes }
        AlertDialog(
            onDismissRequest = { pendingBatchDeleteItems = null },
            title = { Text(stringRes("delete_downloaded", "Delete downloaded"), fontWeight = FontWeight.Bold) },
            text = {
                Text("${itemsToDelete.size} • ${formatBytes(totalFreed)}")
            },
            dismissButton = {
                TextButton(onClick = { pendingBatchDeleteItems = null }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        itemsToDelete.forEach { row ->
                            if (entry.mediaType == MediaType.ANIME) {
                                allEpisodesForTitle.firstOrNull { it.id == row.id }?.let { ep ->
                                    appState.downloadManager.deleteEpisodeDownload(entry, ep)
                                }
                            } else {
                                allChaptersForTitle.firstOrNull { it.id == row.id }?.let { ch ->
                                    appState.downloadManager.deleteChapterDownload(entry, ch)
                                }
                            }
                        }
                        pendingBatchDeleteItems = null
                        selectedItemIds = emptySet()
                        refreshTick++
                        appState.showMessage(
                            "${strings.getOrDefault("action_delete", "Deleted")}: ${formatBytes(totalFreed)}",
                        )
                    },
                ) {
                    Text(
                        stringRes("action_delete", "Delete"),
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
        )
    }
}
