package eu.kanade.presentation.more.storage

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
internal fun StorageLegendDot(label: String, sizeText: String, color: Color) {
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

