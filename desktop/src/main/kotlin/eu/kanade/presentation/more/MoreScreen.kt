package eu.kanade.presentation.more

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
internal fun ToolTopBar(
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

internal fun copyTextToClipboard(text: String) {
    runCatching {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
    }
}

internal fun computeFolderBytes(dir: java.io.File): Long {
    if (!dir.exists()) return 0L
    return runCatching {
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)
}

internal fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.getDefault(), "%.2f GB", mb / 1024.0)
    } else {
        String.format(Locale.getDefault(), "%.1f MB", mb)
    }
}

internal fun formatWatchDuration(totalSeconds: Long): String {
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
