package com.animetail.desktop.ui.screens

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

@Composable
fun MoreScreen(appState: DesktopAppState) {
    val settings by appState.settingsStore.settings.collectAsState()
    val downloadQueue by appState.downloadManager.queue.collectAsState()
    val dbVersion by appState.db.changes.collectAsState()
    var showStreamDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val pendingQueueCount = remember(downloadQueue) {
        downloadQueue.count { it.status != DownloadStatus.COMPLETED }
    }
    val errorQueueCount = remember(downloadQueue) {
        downloadQueue.count { it.status == DownloadStatus.ERROR }
    }
    val totalStorageBytes = remember(dbVersion, downloadQueue.size) {
        appState.downloadManager.totalDownloadStorageBytes() +
            computeFolderBytes(appState.paths.imageCacheDir) +
            computeFolderBytes(appState.paths.dexCacheDir)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item { LogoHeader() }

            item {
                SwitchPreferenceWidget(
                    title = stringRes("label_downloaded_only", "Downloaded only"),
                    subtitle = stringRes("downloaded_only_summary", "Filters all entries in your library"),
                    icon = Icons.Default.CloudOff,
                    checked = settings.downloadedOnly,
                    onCheckedChanged = { enabled ->
                        appState.settingsStore.update { it.copy(appExtra = it.appExtra.copy(downloadedOnly = enabled)) }
                    },
                )
                SwitchPreferenceWidget(
                    title = stringRes("pref_incognito_mode", "Incognito mode"),
                    subtitle = stringRes("pref_incognito_mode_summary", "Pauses reading and watch history"),
                    icon = Icons.Default.VisibilityOff,
                    checked = settings.incognitoMode,
                    onCheckedChanged = { enabled ->
                        appState.settingsStore.update { it.copy(incognitoMode = enabled) }
                    },
                )
                HorizontalDivider()
            }

            item {
                TextPreferenceWidget(
                    title = stringRes("label_downloaded", "Downloaded"),
                    subtitle = stringRes("pref_category_downloads", "Downloads"),
                    icon = Icons.Default.DownloadForOffline,
                    onClick = { appState.push(DesktopRoute.DownloadsLibrary) },
                )
                val queueSubtitle = when {
                    errorQueueCount > 0 ->
                        "$pendingQueueCount • ${stringRes("desktop_download_issues", "Download issues")}: " +
                            "$errorQueueCount"

                    pendingQueueCount > 0 -> "$pendingQueueCount"

                    else -> stringRes("desktop_download_queue_empty", "No active downloads")
                }
                TextPreferenceWidget(
                    title = stringRes("label_download_queue", "Download queue"),
                    subtitle = queueSubtitle,
                    icon = Icons.Default.Download,
                    onClick = { appState.push(DesktopRoute.DownloadQueue) },
                )
                TextPreferenceWidget(
                    title = stringRes("label_storage", "Storage"),
                    subtitle = formatBytes(totalStorageBytes),
                    icon = Icons.Default.Storage,
                    onClick = { appState.push(DesktopRoute.Storage) },
                )
                TextPreferenceWidget(
                    title = stringRes("categories", "Categories"),
                    subtitle = stringRes("action_edit_categories", "Edit categories"),
                    icon = Icons.AutoMirrored.Filled.Label,
                    onClick = { appState.push(DesktopRoute.CategoriesManager) },
                )
                TextPreferenceWidget(
                    title = stringRes("label_stats", "Statistics"),
                    subtitle = stringRes("label_overview_section", "Overview"),
                    icon = Icons.Default.BarChart,
                    onClick = { appState.push(DesktopRoute.Stats) },
                )
                TextPreferenceWidget(
                    title = stringRes("label_library_update_errors", "Library update errors"),
                    subtitle = stringRes("action_show_errors", "Tap to see details"),
                    icon = Icons.Default.ErrorOutline,
                    onClick = { appState.push(DesktopRoute.LibraryUpdateErrors) },
                )
                TextPreferenceWidget(
                    title = stringRes("network_stream", "Network stream"),
                    subtitle = "HTTP / HLS / MKV / magnet",
                    icon = Icons.Default.Stream,
                    onClick = { showStreamDialog = true },
                )
                TextPreferenceWidget(
                    title = stringRes("label_migration", "Migrate"),
                    subtitle = stringRes("desktop_mass_migration", "Mass migration"),
                    icon = Icons.Default.SwapHoriz,
                    onClick = { appState.push(DesktopRoute.Migration()) },
                )
                HorizontalDivider()
            }

            item {
                if (settings.appLockEnabled && settings.appLockPinHash.isNotBlank()) {
                    TextPreferenceWidget(
                        title = stringRes("lock_with_biometrics", "Lock app"),
                        subtitle = stringRes("pref_category_security", "Security and privacy"),
                        icon = Icons.Default.Lock,
                        onClick = { appState.lockApp() },
                    )
                }
                TextPreferenceWidget(
                    title = stringRes("label_settings", "Settings"),
                    subtitle = stringRes("pref_category_appearance", "Appearance") + " • " +
                        stringRes("pref_category_reader", "Reader") + " • " +
                        stringRes("label_data_storage", "Data and storage"),
                    icon = Icons.Default.Settings,
                    onClick = { appState.push(DesktopRoute.Settings()) },
                )
                TextPreferenceWidget(
                    title = stringRes("pref_category_about", "About"),
                    subtitle = "${stringRes("desktop_app_title", "Animetail Desktop")} v${DesktopAppState.APP_VERSION}",
                    icon = Icons.Default.Info,
                    onClick = { appState.push(DesktopRoute.Settings("ABOUT")) },
                )
            }
        }
        DesktopVerticalScrollbar(listState)
    }

    if (showStreamDialog) {
        NetworkStreamDialog(
            appState = appState,
            onPlay = { title, url, headers ->
                showStreamDialog = false
                appState.openDirectStream(title, url, headers)
            },
            onDismiss = { showStreamDialog = false },
        )
    }
}

@Composable
private fun ToolTopBar(
    title: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringRes("action_webview_back", "Back"),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            actions()
        }
    }
}

@Composable
fun StatsScreen(appState: DesktopAppState) {
    var activeType by remember { mutableStateOf(MediaType.ANIME) }
    val dbVersion by appState.db.changes.collectAsState()
    val scrollState = rememberScrollState()
    val strings = LocalStrings.current

    val stats = remember(dbVersion, activeType) {
        appState.db.computeStats(activeType)
    }
    val downloadedCount = remember(dbVersion, activeType) {
        appState.downloadManager.getDownloadedTitles()
            .filter { it.entry.mediaType == activeType }
            .sumOf { it.downloadedCount }
    }
    val loggedInTrackerCount = remember(activeType) {
        appState.trackerManager.loggedInTrackers(activeType).size
    }
    val localCount = stats.sourceCounts[0L] ?: 0
    val meanScoreText = if (stats.meanScore > 0.0) {
        String.format(strings.locale, "%.2f ★", stats.meanScore)
    } else {
        stringRes("not_applicable", "N/A")
    }
    val durationText = if (activeType == MediaType.ANIME) {
        formatWatchDuration(stats.totalWatchTimeSeconds)
    } else {
        "${stats.totalPagesRead}"
    }
    val topGenres = remember(stats) {
        stats.genreCounts.entries.sortedByDescending { it.value }.take(10)
    }
    val statusEntries = remember(stats) {
        stats.statusCounts.entries.sortedByDescending { it.value }
    }
    val topSources = remember(stats, activeType) {
        stats.sourceCounts.entries
            .sortedByDescending { it.value }
            .take(10)
            .map { (srcId, count) ->
                val name = appState.extensionManager.getSourceName(activeType, srcId)
                name to count
            }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ToolTopBar(title = stringRes("label_stats", "Statistics"), onBack = { appState.pop() })
        PrimaryTabRow(selectedTabIndex = if (activeType == MediaType.ANIME) 0 else 1) {
            Tab(
                selected = activeType == MediaType.ANIME,
                onClick = { activeType = MediaType.ANIME },
                text = { Text(stringRes("label_anime", "Anime")) },
            )
            Tab(
                selected = activeType == MediaType.MANGA,
                onClick = { activeType = MediaType.MANGA },
                text = { Text(stringRes("label_manga", "Manga")) },
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StatsOverviewCard(
                    title = stringRes("label_overview_section", "Overview"),
                    items = listOf(
                        Triple(
                            Icons.Outlined.CollectionsBookmark,
                            stats.totalEntries.toString(),
                            stringRes("in_library", "In library"),
                        ),
                        Triple(
                            Icons.Outlined.Schedule,
                            durationText,
                            if (activeType == MediaType.ANIME) {
                                stringRes("label_watched_duration", "Watch duration")
                            } else {
                                stringRes("label_read_duration", "Pages read")
                            },
                        ),
                        Triple(
                            Icons.Outlined.LocalLibrary,
                            stats.completedEntries.toString(),
                            stringRes("label_completed_titles", "Completed"),
                        ),
                    ),
                )
                StatsCard(
                    title = stringRes("label_titles_section", "Titles"),
                    metrics = listOf(
                        stringRes("label_started", "Started") to stats.startedEntries.toString(),
                        stringRes("label_local", "Local") to localCount.toString(),
                        stringRes("label_completed_titles", "Completed") to stats.completedEntries.toString(),
                    ),
                )
                StatsCard(
                    title = if (activeType == MediaType.ANIME) {
                        stringRes("episodes", "Episodes")
                    } else {
                        stringRes("chapters", "Chapters")
                    },
                    metrics = listOf(
                        stringRes("label_total_chapters", "Total") to stats.totalItems.toString(),
                        (
                            if (activeType == MediaType.ANIME) {
                                stringRes("label_watched_episodes", "Watched")
                            } else {
                                stringRes("label_read_chapters", "Read")
                            }
                            ) to stats.consumedItems.toString(),
                        stringRes("label_downloaded", "Downloaded") to downloadedCount.toString(),
                    ),
                )
                StatsCard(
                    title = stringRes("label_tracker_section", "Trackers"),
                    metrics = listOf(
                        stringRes("label_tracked_titles", "Tracked") to stats.totalTracked.toString(),
                        stringRes("label_mean_score", "Mean score") to meanScoreText,
                        stringRes("label_used", "Used") to loggedInTrackerCount.toString(),
                    ),
                )

                // Visual Horizontal Progress Bars: Status Distribution
                if (statusEntries.isNotEmpty() && stats.totalEntries > 0) {
                    StatsProgressBarsCard(
                        title = stringRes("desktop_stats_status_dist", "Status distribution"),
                        totalBase = stats.totalEntries,
                        rows = statusEntries.map { (statusCode, count) ->
                            StatsBarRow(
                                label = localizedMediaStatus(statusCode),
                                count = count,
                                color = statusBarColor(statusCode),
                            )
                        },
                    )
                }

                // Visual Horizontal Progress Bars: Top Genres
                if (topGenres.isNotEmpty() && stats.totalEntries > 0) {
                    val primary = MaterialTheme.colorScheme.primary
                    StatsProgressBarsCard(
                        title = stringRes("desktop_stats_top_genres", "Top genres"),
                        totalBase = stats.totalEntries,
                        rows = topGenres.map { (genre, count) ->
                            StatsBarRow(label = genre, count = count, color = primary)
                        },
                    )
                }

                // Visual Horizontal Progress Bars: Top Sources
                if (topSources.isNotEmpty() && stats.totalEntries > 0) {
                    val tertiary = MaterialTheme.colorScheme.tertiary
                    StatsProgressBarsCard(
                        title = stringRes("desktop_stats_top_sources", "Top sources"),
                        totalBase = stats.totalEntries,
                        rows = topSources.map { (sourceName, count) ->
                            StatsBarRow(label = sourceName, count = count, color = tertiary)
                        },
                    )
                }
            }
            DesktopVerticalScrollbar(scrollState)
        }
    }
}

private data class StatsBarRow(
    val label: String,
    val count: Int,
    val color: Color,
)

@Composable
private fun localizedMediaStatus(status: Int): String = when (status) {
    MediaStatus.ONGOING -> stringRes("ongoing", "Ongoing")
    MediaStatus.COMPLETED -> stringRes("completed", "Completed")
    MediaStatus.LICENSED -> stringRes("licensed", "Licensed")
    MediaStatus.PUBLISHING_FINISHED -> stringRes("publishing_finished", "Publishing finished")
    MediaStatus.CANCELLED -> stringRes("cancelled", "Cancelled")
    MediaStatus.ON_HIATUS -> stringRes("on_hiatus", "On hiatus")
    MediaStatus.UPCOMING -> stringRes("upcoming", "Upcoming")
    else -> stringRes("unknown", "Unknown")
}

@Composable
private fun statusBarColor(status: Int): Color = when (status) {
    MediaStatus.ONGOING -> MaterialTheme.colorScheme.primary
    MediaStatus.COMPLETED -> Color(0xFF4CAF50)
    MediaStatus.LICENSED -> MaterialTheme.colorScheme.secondary
    MediaStatus.PUBLISHING_FINISHED -> Color(0xFF00897B)
    MediaStatus.CANCELLED -> MaterialTheme.colorScheme.error
    MediaStatus.ON_HIATUS -> Color(0xFFFFA000)
    MediaStatus.UPCOMING -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.outline
}

@Composable
private fun StatsOverviewCard(
    title: String,
    items: List<Triple<ImageVector, String, String>>,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items.forEach { (icon, value, label) ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsProgressBarsCard(
    title: String,
    totalBase: Int,
    rows: List<StatsBarRow>,
) {
    val maxCount = (rows.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
    val safeTotal = totalBase.coerceAtLeast(1)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            rows.forEach { row ->
                val fraction = (row.count.toFloat() / maxCount.toFloat()).coerceIn(0.03f, 1f)
                val pct = (row.count * 100f / safeTotal).toInt()
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = row.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "${row.count} ($pct%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(row.color),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsCard(
    title: String,
    metrics: List<Pair<String, String>>,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                metrics.forEach { (label, value) ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = value,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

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
private fun DownloadQueueItemCard(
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

private enum class DownloadSortMode {
    NUMBER,
    TITLE,
    SIZE,
}

private data class DownloadedSourceGroup(
    val sourceId: Long,
    val sourceName: String,
    val mediaType: MediaType,
    val titles: List<DownloadedTitleSummary>,
    val totalItems: Int,
    val totalBytes: Long,
)

private data class DownloadedItemRow(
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

@Composable
fun LibraryUpdateErrorsScreen(appState: DesktopAppState) {
    val dbVersion by appState.db.changes.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    val listState = rememberLazyListState()
    val strings = LocalStrings.current

    val errors = remember(dbVersion) {
        appState.db.getLibraryUpdateErrors()
    }
    val grouped = remember(errors) {
        errors.groupBy { it.message.ifBlank { strings.getOrDefault("unknown_error", "Unknown error") } }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ToolTopBar(
            title = stringRes("label_library_update_errors", "Library update errors"),
            onBack = { appState.pop() },
            actions = {
                if (errors.isNotEmpty()) {
                    OutlinedButton(onClick = { appState.db.clearLibraryUpdateErrors() }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringRes("desktop_clear", "Clear"))
                    }
                }
            },
        )

        if (errors.isEmpty()) {
            EmptyState(
                icon = Icons.Default.CheckCircle,
                title = stringRes("empty_screen", "No errors"),
                subtitle = stringRes("no_results_found", "No library update errors recorded."),
            )
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    grouped.forEach { (message, itemsForMsg) ->
                        item(key = "err_group_$message") {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.38f),
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = message,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                    Text(
                                        text = "${itemsForMsg.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    HorizontalDivider()
                                    itemsForMsg.forEach { err ->
                                        val timeLabel = if (err.timestamp > 0L) {
                                            formatRelativeDateTime(err.timestamp, settings)
                                        } else {
                                            ""
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    val entry = appState.db.getEntryById(err.entryId)
                                                    if (entry != null) {
                                                        appState.push(DesktopRoute.Detail(entry))
                                                    } else {
                                                        appState.showMessage(
                                                            strings.getOrDefault("no_results_found", "Not found"),
                                                        )
                                                    }
                                                }
                                                .padding(vertical = 6.dp, horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = err.entryTitle,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = listOfNotNull(
                                                    err.mediaType.name,
                                                    timeLabel.takeIf { it.isNotBlank() },
                                                ).joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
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
    val dbVersion by appState.db.changes.collectAsState()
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
        appState.db.getLibraryEntries(activeMediaType)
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
                                    Icons.Default.Deselect,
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
                                                Icons.Default.Numbers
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

@Composable
fun CategoriesManagerScreen(appState: DesktopAppState) {
    var activeType by remember { mutableStateOf(MediaType.ANIME) }
    val dbVersion by appState.db.changes.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CategoryItem?>(null) }
    var deleteTarget by remember { mutableStateOf<CategoryItem?>(null) }
    val listState = rememberLazyListState()

    val categories = remember(dbVersion, activeType) {
        appState.db.getCategories(activeType)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ToolTopBar(
            title = stringRes("categories", "Categories"),
            onBack = { appState.pop() },
            actions = {
                FilledTonalButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringRes("action_add", "Add"))
                }
            },
        )
        PrimaryTabRow(selectedTabIndex = if (activeType == MediaType.ANIME) 0 else 1) {
            Tab(
                selected = activeType == MediaType.ANIME,
                onClick = { activeType = MediaType.ANIME },
                text = { Text(stringRes("label_anime", "Anime")) },
            )
            Tab(
                selected = activeType == MediaType.MANGA,
                onClick = { activeType = MediaType.MANGA },
                text = { Text(stringRes("label_manga", "Manga")) },
            )
        }

        if (categories.isEmpty()) {
            EmptyState(
                icon = Icons.AutoMirrored.Filled.Label,
                title = stringRes("information_empty_category", "No categories"),
                subtitle = stringRes("action_add_category", "Add category"),
            )
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(categories, key = { _, cat -> cat.id }) { index, category ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (category.hidden) {
                                        Icons.Default.Lock
                                    } else {
                                        Icons.AutoMirrored.Filled.Label
                                    },
                                    contentDescription = null,
                                    tint = if (category.hidden) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = category.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    if (category.hidden) {
                                        Text(
                                            text = stringRes("pref_category_security", "Hidden category"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary,
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        enabled = index > 0,
                                        onClick = {
                                            swapCategoryOrder(appState, categories, index, index - 1)
                                        },
                                    ) {
                                        Icon(
                                            Icons.Default.ArrowUpward,
                                            contentDescription = stringRes("action_asc", "Move up"),
                                        )
                                    }
                                    IconButton(
                                        enabled = index < categories.lastIndex,
                                        onClick = {
                                            swapCategoryOrder(appState, categories, index, index + 1)
                                        },
                                    ) {
                                        Icon(
                                            Icons.Default.ArrowDownward,
                                            contentDescription = stringRes("action_desc", "Move down"),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            appState.db.setCategoryHidden(category.id, !category.hidden)
                                        },
                                    ) {
                                        Icon(
                                            imageVector = if (category.hidden) {
                                                Icons.Default.Lock
                                            } else {
                                                Icons.Default.LockOpen
                                            },
                                            contentDescription = stringRes("pref_category_security", "Hidden"),
                                            tint = if (category.hidden) {
                                                MaterialTheme.colorScheme.tertiary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                    IconButton(onClick = { renameTarget = category }) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = stringRes("action_rename_category", "Rename"),
                                        )
                                    }
                                    IconButton(onClick = { deleteTarget = category }) {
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
                }
                DesktopVerticalScrollbar(listState)
            }
        }
    }

    if (showCreateDialog) {
        CategoryNameDialog(
            title = stringRes("action_add_category", "Add category"),
            initialName = "",
            confirmLabel = stringRes("action_add", "Add"),
            onConfirm = { name ->
                appState.db.upsertCategory(activeType, name, order = categories.size.toLong())
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false },
        )
    }

    renameTarget?.let { cat ->
        CategoryNameDialog(
            title = stringRes("action_rename_category", "Rename category"),
            initialName = cat.name,
            confirmLabel = stringRes("action_save", "Save"),
            onConfirm = { newName ->
                appState.db.renameCategory(cat.id, newName)
                renameTarget = null
            },
            onDismiss = { renameTarget = null },
        )
    }

    deleteTarget?.let { cat ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringRes("delete_category", "Delete category"), fontWeight = FontWeight.Bold) },
            text = { Text(stringRes("delete_category_confirmation", "Delete \"%s\"?", cat.name)) },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        appState.db.deleteCategory(cat.id)
                        deleteTarget = null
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

@Composable
private fun CategoryNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringRes("name", "Name")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onConfirm(name.trim()) },
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
    )
}

private fun swapCategoryOrder(
    appState: DesktopAppState,
    categories: List<CategoryItem>,
    fromIndex: Int,
    toIndex: Int,
) {
    val reordered = categories.toMutableList()
    val item = reordered.removeAt(fromIndex)
    reordered.add(toIndex, item)
    reordered.forEachIndexed { idx, cat ->
        appState.db.upsertCategory(
            mediaType = cat.mediaType,
            name = cat.name,
            order = idx.toLong(),
            flags = cat.flags,
            notify = idx == reordered.lastIndex,
        )
    }
}

@Composable
fun NetworkStreamDialog(
    onPlay: (title: String, url: String, headers: Map<String, String>) -> Unit,
    onDismiss: () -> Unit,
    appState: DesktopAppState? = null,
) {
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var userAgent by remember { mutableStateOf("") }
    var referer by remember { mutableStateOf("") }
    var resolving by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    val defaultStreamTitle = stringRes("network_stream", "Network stream")
    val isTorrent = remember(url) { TorrentStreamService.isTorrentUrl(url) }
    val streamUrlLabel = stringRes("desktop_stream_url_label", "URL (HLS / MP4 / MKV / magnet)")
    val refererLabel = stringRes("network_stream_referer_label", "Referer header")
    val userAgentLabel = stringRes("pref_user_agent_string", "User-Agent")

    AlertDialog(
        onDismissRequest = { if (!resolving) onDismiss() },
        title = { Text(defaultStreamTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        errorText = null
                    },
                    label = { Text(streamUrlLabel) },
                    placeholder = { Text("https://... / magnet:?xt=...") },
                    singleLine = true,
                    enabled = !resolving,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (isTorrent) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (resolving) {
                                stringRes("desktop_torrent_connecting", "Connecting to TorrServer…")
                            } else {
                                stringRes("pref_player_torrents", "Torrent") + " (TorrServer)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringRes("title", "Title")) },
                    singleLine = true,
                    enabled = !resolving,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = userAgent,
                    onValueChange = { userAgent = it },
                    label = { Text(userAgentLabel) },
                    singleLine = true,
                    enabled = !resolving,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = referer,
                    onValueChange = { referer = it },
                    label = { Text(refererLabel) },
                    singleLine = true,
                    enabled = !resolving,
                    modifier = Modifier.fillMaxWidth(),
                )
                errorText?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !resolving, onClick = onDismiss) { Text(stringRes("action_cancel", "Cancel")) }
        },
        confirmButton = {
            Button(
                enabled = url.isNotBlank() && !resolving,
                colors = ButtonDefaults.buttonColors(),
                onClick = {
                    val headers = buildMap {
                        if (userAgent.isNotBlank()) put("User-Agent", userAgent.trim())
                        if (referer.isNotBlank()) put("Referer", referer.trim())
                    }.toMutableMap()
                    val finalTitle = title.trim().ifBlank { defaultStreamTitle }
                    val trimmedUrl = url.trim()
                    if (isTorrent && appState != null) {
                        resolving = true
                        errorText = null
                        scope.launch {
                            val cfg = TorrentServerConfig.fromSettings(appState.settingsStore.current)
                            val service = TorrentStreamService(appState.networkHelper.client)
                            val result = withContext(Dispatchers.IO) {
                                service.resolveToStreamUrl(cfg, trimmedUrl)
                            }
                            resolving = false
                            result.onSuccess { resolvedUrl ->
                                cfg.authHeader()?.let { headers["Authorization"] = it }
                                onPlay(finalTitle, resolvedUrl, headers)
                            }.onFailure { err ->
                                errorText = err.message ?: "TorrServer error"
                            }
                        }
                    } else {
                        onPlay(finalTitle, trimmedUrl, headers)
                    }
                },
            ) {
                Text(stringRes("network_stream_play", "Play stream"))
            }
        },
    )
}

@Composable
fun StorageScreen(appState: DesktopAppState) {
    val dbVersion by appState.db.changes.collectAsState()
    val queue by appState.downloadManager.queue.collectAsState()
    var activeType by remember { mutableStateOf(MediaType.ANIME) }
    var deleteTarget by remember { mutableStateOf<DownloadedTitleSummary?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val strings = LocalStrings.current

    val allTitles = remember(dbVersion, queue.size, refreshTick) {
        appState.downloadManager.getDownloadedTitles().sortedByDescending { it.totalSizeBytes }
    }
    val animeBytes = remember(allTitles) {
        allTitles.filter { it.entry.mediaType == MediaType.ANIME }.sumOf { it.totalSizeBytes }
    }
    val mangaBytes = remember(allTitles) {
        allTitles.filter { it.entry.mediaType == MediaType.MANGA }.sumOf { it.totalSizeBytes }
    }
    val cacheBytes = remember(refreshTick) {
        computeFolderBytes(appState.paths.imageCacheDir) +
            computeFolderBytes(appState.paths.dexCacheDir) +
            computeFolderBytes(appState.paths.networkCacheDir)
    }
    val totalBytes = (animeBytes + mangaBytes + cacheBytes).coerceAtLeast(1L)
    val visibleTitles = remember(allTitles, activeType) {
        allTitles.filter { it.entry.mediaType == activeType }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ToolTopBar(
            title = stringRes("label_storage", "Storage"),
            onBack = { appState.pop() },
            actions = {
                IconButton(onClick = { refreshTick++ }) {
                    Icon(Icons.Default.Refresh, contentDescription = stringRes("action_retry", "Refresh"))
                }
            },
        )

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "${stringRes("label_storage", "Storage")}: ${formatBytes(animeBytes + mangaBytes + cacheBytes)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            ) {
                val animeFrac = (animeBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                val mangaFrac = (mangaBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                val cacheFrac = (cacheBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                if (animeFrac > 0.005f) {
                    Box(
                        modifier = Modifier
                            .weight(animeFrac)
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
                if (mangaFrac > 0.005f) {
                    Box(
                        modifier = Modifier
                            .weight(mangaFrac)
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.tertiary),
                    )
                }
                if (cacheFrac > 0.005f) {
                    Box(
                        modifier = Modifier
                            .weight(cacheFrac)
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.secondary),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StorageLegendDot(
                    stringRes("label_anime", "Anime"),
                    formatBytes(animeBytes),
                    MaterialTheme.colorScheme.primary,
                )
                StorageLegendDot(
                    stringRes("label_manga", "Manga"),
                    formatBytes(mangaBytes),
                    MaterialTheme.colorScheme.tertiary,
                )
                StorageLegendDot(
                    stringRes("pref_clear_chapter_cache", "Cache"),
                    formatBytes(cacheBytes),
                    MaterialTheme.colorScheme.secondary,
                )
            }
        }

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

        if (visibleTitles.isEmpty()) {
            EmptyState(
                title = stringRes("information_no_downloads", "No downloads"),
                subtitle = stringRes("empty_screen", "Nothing here"),
            )
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    items(visibleTitles, key = { it.entry.id }) { summary ->
                        val sourceName = appState.resolveEntrySourceName(summary.entry)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { appState.push(DesktopRoute.Detail(summary.entry)) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ItemCoverBook(
                                url = summary.entry.effectiveCoverUrl,
                                contentDescription = summary.entry.effectiveTitle,
                                modifier = Modifier.width(42.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = summary.entry.effectiveTitle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "$sourceName • ${summary.downloadedCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = formatBytes(summary.totalSizeBytes),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            IconButton(onClick = { deleteTarget = summary }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = stringRes("delete_downloaded", "Delete downloaded"),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    }
                }
                DesktopVerticalScrollbar(listState)
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringRes("delete_downloaded", "Delete downloaded")) },
            text = {
                Text("${target.entry.effectiveTitle} (${formatBytes(target.totalSizeBytes)})")
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text(stringRes("action_cancel", "Cancel")) }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        val freed = appState.downloadManager.deleteAllDownloadsForEntry(target.entry)
                        deleteTarget = null
                        refreshTick++
                        appState.showMessage(
                            "${strings.getOrDefault("action_delete", "Deleted")}: ${formatBytes(freed)}",
                        )
                    },
                ) { Text(stringRes("action_delete", "Delete")) }
            },
        )
    }
}

@Composable
private fun StorageLegendDot(label: String, sizeText: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Text(
            text = "$label: $sizeText",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun copyTextToClipboard(text: String) {
    runCatching {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
    }
}

private fun computeFolderBytes(dir: java.io.File): Long {
    if (!dir.exists()) return 0L
    return runCatching {
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.getDefault(), "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.getDefault(), "%.1f MB", mb)
    }
}

private fun formatWatchDuration(totalSeconds: Long): String {
    if (totalSeconds <= 0L) return "0m"
    val days = totalSeconds / 86_400L
    val hours = (totalSeconds % 86_400L) / 3_600L
    val mins = (totalSeconds % 3_600L) / 60L
    return buildString {
        if (days > 0L) append("${days}d ")
        if (hours > 0L || days > 0L) append("${hours}h ")
        append("${mins}m")
    }.trim()
}
