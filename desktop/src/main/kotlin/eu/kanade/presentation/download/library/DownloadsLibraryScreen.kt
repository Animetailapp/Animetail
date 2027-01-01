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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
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
import com.animetail.desktop.data.getChapterItems
import com.animetail.desktop.data.getEpisodeItems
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
import eu.kanade.presentation.download.DownloadQueueList
import eu.kanade.presentation.download.DownloadQueueListEntry
import eu.kanade.presentation.download.library.catalog.DeleteDownloadedTitlesDialog
import eu.kanade.presentation.download.library.catalog.DownloadFeatureCarousel
import eu.kanade.presentation.download.library.catalog.DownloadMediaTabs
import eu.kanade.presentation.download.library.catalog.DownloadSortMode
import eu.kanade.presentation.download.library.catalog.DownloadedTitlesGrid
import eu.kanade.presentation.download.library.catalog.DownloadedTitlesOverflowMenu
import eu.kanade.presentation.download.library.catalog.DownloadedTitlesSearchBar
import eu.kanade.presentation.download.library.catalog.downloadSortLabel
import eu.kanade.presentation.download.library.components.DownloadSelectionToolbar
import eu.kanade.presentation.download.library.components.DownloadedItemTexts
import eu.kanade.presentation.download.library.components.DownloadsCastMiniPlayer
import eu.kanade.presentation.download.library.components.DownloadsLoadError
import eu.kanade.presentation.download.library.components.DownloadsSectionHeader
import eu.kanade.presentation.download.library.title.DownloadItemActions
import eu.kanade.presentation.download.library.title.DownloadItemMetadataReader
import eu.kanade.presentation.download.library.title.DownloadedFile
import eu.kanade.presentation.download.library.title.DownloadedItem
import eu.kanade.presentation.download.library.title.DownloadedItems
import eu.kanade.presentation.download.library.title.DownloadedTitleDetails
import eu.kanade.presentation.more.ToolTopBar
import eu.kanade.presentation.more.computeFolderBytes
import eu.kanade.presentation.more.copyTextToClipboard
import eu.kanade.presentation.more.formatBytes
import eu.kanade.presentation.more.formatWatchDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.DeleteSweep
import mihon.icons.materialsymbols.rounded.SortByAlpha
import mihon.icons.materialsymbols.roundedfilled.CheckCircle
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.util.Locale

@Composable
fun DownloadQueueScreen(appState: DesktopAppState) {
    val queue by appState.downloadManager.queue.collectAsState()
    val isPaused by appState.downloadManager.isPaused.collectAsState()
    val strings = LocalStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCastDialog by remember { mutableStateOf(false) }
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
                            MaterialSymbols.Rounded.DeleteSweep,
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
                    subtitle = stringRes(
                        "desktop_download_queue_empty",
                        "Queued episodes and chapters will appear here.",
                    ),
                )
            } else {
                val queueEntries = remember(queue, isPaused) {
                    queue.map { task ->
                        val statusText = when (task.status) {
                            DownloadStatus.QUEUED -> "Queued"

                            DownloadStatus.DOWNLOADING -> if (task.totalBytes > 0L) {
                                "${formatBytes(task.bytesDownloaded)} / ${formatBytes(task.totalBytes)}"
                            } else {
                                "${(task.progress * 100).toInt()}%"
                            }

                            DownloadStatus.PAUSED -> "Paused"

                            DownloadStatus.COMPLETED -> "Completed"

                            DownloadStatus.ERROR -> task.errorMessage ?: "Error"
                        }
                        DownloadQueueListEntry(
                            id = task.id,
                            entryTitle = task.entryTitle,
                            itemName = task.itemName,
                            progress = task.progress,
                            statusText = statusText,
                            isPaused = isPaused || task.status == DownloadStatus.PAUSED,
                        )
                    }
                }
                DownloadsSectionHeader(
                    title = stringRes("label_download_queue", "Download queue"),
                    trailingText = "${queue.size} • ${formatBytes(queue.sumOf { it.totalBytes })}",
                )
                DownloadQueueList(
                    items = queueEntries,
                    onTogglePause = {
                        if (isPaused) appState.downloadManager.resume() else appState.downloadManager.pause()
                    },
                    onCancel = { entry -> appState.downloadManager.cancelTask(entry.id) },
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        } else {
            if (failedTasks.isEmpty()) {
                EmptyState(
                    icon = MaterialSymbols.RoundedFilled.CheckCircle,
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
        DownloadsCastMiniPlayer(onOpenCastSheet = { showCastDialog = true })
    }
    if (showCastDialog) {
        com.animetail.desktop.player.CastPickerAndQueueDialog(
            onDismiss = { showCastDialog = false },
        )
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

internal data class DownloadedSourceGroup(
    val sourceId: Long,
    val sourceName: String,
    val mediaType: MediaType,
    val titles: List<DownloadedTitleSummary>,
    val totalItems: Int,
    val totalBytes: Long,
)

/**
 * Full Android Downloads Library connected to all ported `presentation/download/library/` components:
 * - Level 1 (Catalog): `DownloadFeatureCarousel`, `DownloadMediaTabs`, `DownloadedTitlesSearchBar`,
 *   `DownloadedTitlesOverflowMenu`, `DownloadedTitlesGrid` (`DownloadStorageCard`, `DownloadedTitlesHeader`,
 *   `DownloadedTitlesEmpty`, `DownloadedTitleCard`, `DownloadStorageSheet`), `DownloadSelectionToolbar`,
 *   `DeleteDownloadedTitlesDialog`, `DownloadsSectionHeader`, `DownloadedItemTexts`, `DownloadsLoadError`,
 *   and `DownloadsCastMiniPlayer`.
 * - Level 2 (Title detail): `DownloadedItems` (`DownloadedTitleHero`, `DownloadedTitleSynopsis`,
 *   `DownloadsFilterControl`, `DownloadedItemsHeader`, `DownloadedItemsEmpty`, `DownloadedItemRow`,
 *   `DeleteDownloadSelectionDialog`, `DownloadedItemDetailsSheet`, `DownloadMediaFormatText`).
 */
@Composable
fun DownloadsLibraryScreen(appState: DesktopAppState) {
    val dbVersion by appState.sqlDelight.changes.collectAsState()
    var refreshTick by remember { mutableIntStateOf(0) }
    var activeType by remember { mutableStateOf(MediaType.ANIME) }
    // Null sourceId = All sources, >= 0 = filter by source
    var selectedSourceId by remember { mutableStateOf<Long?>(null) }
    var selectedEntry by remember { mutableStateOf<MediaEntry?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(DownloadSortMode.TITLE) }
    var sortAsc by remember { mutableStateOf(true) }
    var selectedTitleIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedItemIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingBatchDeleteTitles by remember { mutableStateOf<List<DownloadedTitleSummary>?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showCastDialog by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }

    val gridState = rememberLazyGridState()
    val itemsGridState = rememberLazyGridState()
    val strings = LocalStrings.current
    val downloadRoot = remember(appState) { appState.downloadManager.downloadRootDir() }
    val volumeTotalBytes = remember(downloadRoot, refreshTick) { downloadRoot.totalSpace.coerceAtLeast(1L) }
    val volumeFreeBytes = remember(downloadRoot, refreshTick) { downloadRoot.usableSpace.coerceAtLeast(0L) }

    val allTitles = remember(dbVersion, refreshTick) {
        runCatching { appState.downloadManager.getDownloadedTitles() }
            .onSuccess { loadError = null }
            .onFailure { loadError = it.message ?: "Failed to load downloads" }
            .getOrDefault(emptyList())
    }
    val animeCount = remember(allTitles) { allTitles.count { it.entry.mediaType == MediaType.ANIME } }
    val mangaCount = remember(allTitles) { allTitles.count { it.entry.mediaType == MediaType.MANGA } }
    val titlesOfType = remember(allTitles, activeType) {
        allTitles.filter { it.entry.mediaType == activeType }
    }
    val sourceGroups = remember(titlesOfType, activeType) {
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
    val visibleTitles = remember(titlesOfType, selectedSourceId, sortMode, sortAsc) {
        val base = if (selectedSourceId == null) {
            titlesOfType
        } else {
            titlesOfType.filter { it.entry.sourceId == selectedSourceId }
        }
        val sorted = when (sortMode) {
            DownloadSortMode.SIZE -> base.sortedBy { it.totalSizeBytes }
            DownloadSortMode.COUNT -> base.sortedBy { it.downloadedCount }
            DownloadSortMode.RECENT -> base.sortedByDescending { it.entry.lastUpdatedAt }
            DownloadSortMode.TITLE -> base.sortedBy { it.entry.effectiveTitle.lowercase(Locale.ROOT) }
        }
        if (sortAsc) sorted else sorted.reversed()
    }
    val featuredTitles = remember(visibleTitles) {
        visibleTitles.sortedByDescending { it.totalSizeBytes }.take(5)
    }

    val activeTitleEntry = selectedEntry
    val allEpisodesForTitle = remember(activeTitleEntry, dbVersion, refreshTick) {
        if (activeTitleEntry?.mediaType == MediaType.ANIME) {
            appState.sqlDelight.getEpisodeItems(activeTitleEntry.id)
        } else {
            emptyList()
        }
    }
    val allChaptersForTitle = remember(activeTitleEntry, dbVersion, refreshTick) {
        if (activeTitleEntry?.mediaType == MediaType.MANGA) {
            appState.sqlDelight.getChapterItems(activeTitleEntry.id)
        } else {
            emptyList()
        }
    }

    val titleDetails = remember(activeTitleEntry, allEpisodesForTitle, allChaptersForTitle, refreshTick) {
        if (activeTitleEntry == null) return@remember null
        val isAnime = activeTitleEntry.mediaType == MediaType.ANIME
        val mappedItems = if (isAnime) {
            allEpisodesForTitle.mapNotNull { ep ->
                val f =
                    appState.downloadManager.getDownloadedEpisodeFile(activeTitleEntry, ep) ?: return@mapNotNull null
                val bytes = computeFolderBytes(f)
                DownloadedItem(
                    id = ep.id,
                    name = ep.name,
                    number = ep.episodeNumber,
                    scanlator = ep.scanlator,
                    file = DownloadedFile(
                        filePath = f.absolutePath,
                        fileName = f.name,
                        bytes = bytes,
                        modifiedAt = f.lastModified(),
                    ),
                    durationMs = ep.totalSeconds.takeIf { it > 0L }?.times(1000L),
                    positionMs = ep.lastSecondSeen.coerceAtLeast(0L) * 1000L,
                    started = ep.lastSecondSeen > 0L,
                    finished = ep.seen,
                    bookmarked = ep.bookmark,
                    previewUrl = ep.previewUrl,
                )
            }
        } else {
            allChaptersForTitle.mapNotNull { ch ->
                val f =
                    appState.downloadManager.getDownloadedChapterPath(activeTitleEntry, ch) ?: return@mapNotNull null
                val bytes = computeFolderBytes(f)
                DownloadedItem(
                    id = ch.id,
                    name = ch.name,
                    number = ch.chapterNumber,
                    scanlator = ch.scanlator,
                    file = DownloadedFile(
                        filePath = f.absolutePath,
                        fileName = f.name,
                        bytes = bytes,
                        modifiedAt = f.lastModified(),
                    ),
                    started = ch.lastPageRead > 0,
                    finished = ch.read,
                    bookmarked = ch.bookmark,
                )
            }
        }
        DownloadedTitleDetails(
            id = activeTitleEntry.id,
            title = activeTitleEntry.effectiveTitle,
            sourceName = appState.extensionManager.getSourceName(activeTitleEntry.mediaType, activeTitleEntry.sourceId),
            cover = activeTitleEntry.effectiveCoverUrl,
            backdrop = activeTitleEntry.backgroundUrl ?: activeTitleEntry.effectiveCoverUrl,
            description = activeTitleEntry.description,
            genres = activeTitleEntry.genres,
            totalBytes = mappedItems.sumOf { it.file?.bytes ?: 0L },
            items = mappedItems,
        )
    }

    val topTitle = activeTitleEntry?.effectiveTitle ?: stringRes("label_downloaded", "Downloads")
    val headerBytes = titleDetails?.totalBytes ?: visibleTitles.sumOf { it.totalSizeBytes }

    Column(modifier = Modifier.fillMaxSize()) {
        ToolTopBar(
            title = topTitle,
            onBack = {
                if (activeTitleEntry != null) {
                    selectedEntry = null
                    selectedItemIds = emptySet()
                } else {
                    appState.pop()
                }
            },
            actions = {
                if (activeTitleEntry == null) {
                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(
                                MaterialSymbols.Rounded.SortByAlpha,
                                contentDescription = stringRes("action_sort", "Sort"),
                            )
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            DownloadSortMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text(downloadSortLabel(mode)) },
                                    onClick = {
                                        sortMode = mode
                                        showSortMenu = false
                                    },
                                )
                            }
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
                    DownloadedTitlesOverflowMenu(
                        onRefresh = { refreshTick++ },
                        onOpenStorage = { appState.push(DesktopRoute.Storage) },
                        onClearAll = {
                            if (titlesOfType.isNotEmpty()) {
                                pendingBatchDeleteTitles = titlesOfType
                            }
                        },
                    )
                } else {
                    IconButton(onClick = { appState.push(DesktopRoute.Detail(activeTitleEntry)) }) {
                        Icon(Icons.Default.Info, contentDescription = stringRes("title", "Open details"))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = formatBytes(headerBytes),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            },
        )

        if (activeTitleEntry == null) {
            if (selectedTitleIds.isNotEmpty()) {
                DownloadSelectionToolbar(
                    selectedCount = selectedTitleIds.size,
                    onSelectAll = { selectedTitleIds = visibleTitles.mapTo(linkedSetOf()) { it.entry.id } },
                    onDeleteSelected = {
                        pendingBatchDeleteTitles = visibleTitles.filter { it.entry.id in selectedTitleIds }
                    },
                    onClearSelection = { selectedTitleIds = emptySet() },
                )
            }
            DownloadedTitlesSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            if (sourceGroups.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedSourceId == null,
                        onClick = { selectedSourceId = null },
                        label = { Text("${stringRes("label_all", "All")} (${titlesOfType.size})") },
                    )
                    sourceGroups.take(6).forEach { group ->
                        FilterChip(
                            selected = selectedSourceId == group.sourceId,
                            onClick = {
                                selectedSourceId = if (selectedSourceId == group.sourceId) null else group.sourceId
                            },
                            label = { Text("${group.sourceName} (${group.titles.size})") },
                        )
                    }
                }
            }
            selectedSourceId?.let { sid ->
                val group = sourceGroups.firstOrNull { it.sourceId == sid }
                if (group != null) {
                    DownloadsSectionHeader(
                        title = group.sourceName,
                        trailingText = DownloadedItemTexts.subtitle(
                            sourceName = "",
                            sizeBytes = group.totalBytes,
                            count = group.totalItems,
                        ),
                    )
                }
            }

            val currentError = loadError
            if (currentError != null) {
                DownloadsLoadError(
                    message = currentError,
                    onRetry = { refreshTick++ },
                    modifier = Modifier.weight(1f),
                )
            } else {
                DownloadedTitlesGrid(
                    titles = visibleTitles,
                    sourceNameResolver = { sid -> appState.extensionManager.getSourceName(activeType, sid) },
                    anime = activeType == MediaType.ANIME,
                    search = searchQuery,
                    storagePath = downloadRoot.absolutePath,
                    volumeTotalBytes = volumeTotalBytes,
                    volumeFreeBytes = volumeFreeBytes,
                    selected = selectedTitleIds,
                    onTitle = { id ->
                        visibleTitles.firstOrNull { it.entry.id == id }?.let { summary ->
                            selectedEntry = summary.entry
                            selectedItemIds = emptySet()
                        }
                    },
                    onToggleSelect = { id ->
                        selectedTitleIds = if (id in selectedTitleIds) {
                            selectedTitleIds - id
                        } else {
                            selectedTitleIds + id
                        }
                    },
                    gridState = gridState,
                    carousel = if (searchQuery.isBlank() && featuredTitles.isNotEmpty()) {
                        {
                            DownloadFeatureCarousel(
                                titles = featuredTitles,
                                sourceNameResolver = { sid ->
                                    appState.extensionManager.getSourceName(activeType, sid)
                                },
                                anime = activeType == MediaType.ANIME,
                                selected = selectedTitleIds,
                                onTitle = { id ->
                                    visibleTitles.firstOrNull { it.entry.id == id }?.let { summary ->
                                        selectedEntry = summary.entry
                                        selectedItemIds = emptySet()
                                    }
                                },
                                onSelect = { id ->
                                    selectedTitleIds = if (id in selectedTitleIds) {
                                        selectedTitleIds - id
                                    } else {
                                        selectedTitleIds + id
                                    }
                                },
                            )
                        }
                    } else {
                        null
                    },
                    mediaTabs = {
                        DownloadMediaTabs(
                            selectedTab = if (activeType == MediaType.ANIME) 0 else 1,
                            animeCount = animeCount,
                            mangaCount = mangaCount,
                            onSelectTab = { index ->
                                activeType = if (index == 0) MediaType.ANIME else MediaType.MANGA
                                selectedSourceId = null
                                selectedTitleIds = emptySet()
                            },
                        )
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        } else if (titleDetails != null) {
            val isAnime = activeTitleEntry.mediaType == MediaType.ANIME
            if (selectedItemIds.isNotEmpty()) {
                DownloadSelectionToolbar(
                    selectedCount = selectedItemIds.size,
                    onSelectAll = { selectedItemIds = titleDetails.items.mapTo(linkedSetOf()) { it.id } },
                    onDeleteSelected = {
                        var freed = 0L
                        selectedItemIds.forEach { itemId ->
                            titleDetails.items.firstOrNull { it.id == itemId }?.file?.let { freed += it.bytes }
                            if (isAnime) {
                                allEpisodesForTitle.firstOrNull { it.id == itemId }?.let { ep ->
                                    appState.downloadManager.deleteEpisodeDownload(activeTitleEntry, ep)
                                }
                            } else {
                                allChaptersForTitle.firstOrNull { it.id == itemId }?.let { ch ->
                                    appState.downloadManager.deleteChapterDownload(activeTitleEntry, ch)
                                }
                            }
                        }
                        selectedItemIds = emptySet()
                        refreshTick++
                        appState.showMessage(
                            "${strings.getOrDefault("action_delete", "Deleted")}: ${formatBytes(freed)}",
                        )
                    },
                    onClearSelection = { selectedItemIds = emptySet() },
                )
            }
            val itemActions = remember(activeTitleEntry, allEpisodesForTitle, allChaptersForTitle) {
                DownloadItemActions(
                    onOpen = { item, _ ->
                        if (isAnime) {
                            allEpisodesForTitle.firstOrNull { it.id == item.id }?.let { ep ->
                                appState.openPlayer(activeTitleEntry, ep, allEpisodesForTitle)
                            }
                        } else {
                            allChaptersForTitle.firstOrNull { it.id == item.id }?.let { ch ->
                                appState.push(DesktopRoute.Reader(activeTitleEntry, ch, allChaptersForTitle))
                            }
                        }
                    },
                    onToggleFinished = { item ->
                        if (isAnime) {
                            appState.sqlDelight.updateEpisodeById(item.id, seen = !item.finished)
                        } else {
                            appState.sqlDelight.updateChapterById(item.id, read = !item.finished)
                        }
                        refreshTick++
                    },
                    onToggleBookmark = { item ->
                        if (isAnime) {
                            appState.sqlDelight.updateEpisodeById(item.id, bookmark = !item.bookmarked)
                        } else {
                            appState.sqlDelight.updateChapterById(item.id, bookmark = !item.bookmarked)
                        }
                        refreshTick++
                    },
                    onToggleSelection = { itemId ->
                        selectedItemIds = if (itemId in selectedItemIds) {
                            selectedItemIds - itemId
                        } else {
                            selectedItemIds + itemId
                        }
                    },
                    onOpenTitle = { appState.push(DesktopRoute.Detail(activeTitleEntry)) },
                    onDelete = { ids ->
                        var freed = 0L
                        ids.forEach { itemId ->
                            titleDetails.items.firstOrNull { it.id == itemId }?.file?.let { freed += it.bytes }
                            if (isAnime) {
                                allEpisodesForTitle.firstOrNull { it.id == itemId }?.let { ep ->
                                    appState.downloadManager.deleteEpisodeDownload(activeTitleEntry, ep)
                                }
                            } else {
                                allChaptersForTitle.firstOrNull { it.id == itemId }?.let { ch ->
                                    appState.downloadManager.deleteChapterDownload(activeTitleEntry, ch)
                                }
                            }
                        }
                        selectedItemIds = selectedItemIds - ids
                        refreshTick++
                        appState.showMessage(
                            "${strings.getOrDefault("action_delete", "Deleted")}: ${formatBytes(freed)}",
                        )
                    },
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                DownloadedItems(
                    details = titleDetails,
                    anime = isAnime,
                    selected = selectedItemIds,
                    actions = itemActions,
                    reader = remember { DownloadItemMetadataReader.defaultLocal() },
                    gridState = itemsGridState,
                )
            }
        }

        DownloadsCastMiniPlayer(onOpenCastSheet = { showCastDialog = true })
    }

    if (showCastDialog) {
        com.animetail.desktop.player.CastPickerAndQueueDialog(
            onDismiss = { showCastDialog = false },
        )
    }

    pendingBatchDeleteTitles?.let { targets ->
        DeleteDownloadedTitlesDialog(
            count = targets.size,
            onConfirm = {
                var freed = 0L
                targets.forEach { freed += appState.downloadManager.deleteAllDownloadsForEntry(it.entry) }
                pendingBatchDeleteTitles = null
                selectedTitleIds = emptySet()
                refreshTick++
                appState.showMessage("${strings.getOrDefault("action_delete", "Deleted")}: ${formatBytes(freed)}")
            },
            onDismiss = { pendingBatchDeleteTitles = null },
        )
    }
}
