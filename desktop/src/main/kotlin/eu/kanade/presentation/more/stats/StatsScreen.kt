package eu.kanade.presentation.more.stats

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
import androidx.compose.runtime.LaunchedEffect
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
import eu.kanade.tachiyomi.ui.stats.anime.AnimeStatsTab
import eu.kanade.tachiyomi.ui.stats.manga.MangaStatsTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.LocalLibrary
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.util.Locale

@Composable
fun StatsScreen(appState: DesktopAppState) {
    var activeType by remember { mutableStateOf(MediaType.ANIME) }
    var viewTab by remember { mutableIntStateOf(0) }
    val dbVersion by appState.sqlDelight.changes.collectAsState()
    val scrollState = rememberScrollState()
    val strings = LocalStrings.current

    val animeStatsVm = remember(appState) { appState.createAnimeStatsViewModel() }
    val mangaStatsVm = remember(appState) { appState.createMangaStatsViewModel() }
    LaunchedEffect(dbVersion, activeType) {
        if (activeType == MediaType.ANIME) {
            animeStatsVm.refresh()
        } else {
            mangaStatsVm.refresh()
        }
    }
    val animeVmState by animeStatsVm.state.collectAsState()
    val mangaVmState by mangaStatsVm.state.collectAsState()
    val mangaPagesRead by mangaStatsVm.totalPagesRead.collectAsState()

    val stats = remember(dbVersion, activeType) {
        appState.sqlDelight.computeStats(activeType, appState.extrasStore)
    }
    val downloadedCount = when (activeType) {
        MediaType.ANIME -> (animeVmState as? StatsScreenState.SuccessAnime)?.episodes?.downloadCount ?: 0
        MediaType.MANGA -> (mangaVmState as? StatsScreenState.SuccessManga)?.chapters?.downloadCount ?: 0
    }
    val loggedInTrackerCount = when (activeType) {
        MediaType.ANIME -> (animeVmState as? StatsScreenState.SuccessAnime)?.trackers?.trackerCount ?: 0
        MediaType.MANGA -> (mangaVmState as? StatsScreenState.SuccessManga)?.trackers?.trackerCount ?: 0
    }
    val localCount = when (activeType) {
        MediaType.ANIME -> (animeVmState as? StatsScreenState.SuccessAnime)?.titles?.localAnimeCount ?: 0
        MediaType.MANGA -> (mangaVmState as? StatsScreenState.SuccessManga)?.titles?.localMangaCount ?: 0
    }
    val meanScore = when (activeType) {
        MediaType.ANIME -> (animeVmState as? StatsScreenState.SuccessAnime)?.trackers?.meanScore ?: Double.NaN
        MediaType.MANGA -> (mangaVmState as? StatsScreenState.SuccessManga)?.trackers?.meanScore ?: Double.NaN
    }
    val meanScoreText = if (!meanScore.isNaN() && meanScore > 0.0) {
        String.format(strings.locale, "%.2f ★", meanScore)
    } else {
        stringRes("not_applicable", "N/A")
    }
    val durationText = when (activeType) {
        MediaType.ANIME -> {
            val seenMs = (animeVmState as? StatsScreenState.SuccessAnime)?.overview?.totalSeenDuration ?: 0L
            formatWatchDuration(seenMs / 1000L)
        }

        MediaType.MANGA -> mangaPagesRead.toString()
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

        PrimaryTabRow(selectedTabIndex = viewTab) {
            Tab(
                selected = viewTab == 0,
                onClick = { viewTab = 0 },
                text = { Text(stringRes("label_overview_section", "Overview")) },
            )
            Tab(
                selected = viewTab == 1,
                onClick = { viewTab = 1 },
                text = { Text(stringRes("desktop_stats_status_dist", "Breakdown")) },
            )
        }

        if (viewTab == 0) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (activeType == MediaType.ANIME) {
                    AnimeStatsTab.Content(
                        viewModel = animeStatsVm,
                        contentPadding = PaddingValues(16.dp),
                    )
                } else {
                    MangaStatsTab.Content(
                        viewModel = mangaStatsVm,
                        contentPadding = PaddingValues(16.dp),
                    )
                }
            }
        } else {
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
                                MaterialSymbols.Rounded.LocalLibrary,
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
}

internal data class StatsBarRow(
    val label: String,
    val count: Int,
    val color: Color,
)

@Composable
internal fun localizedMediaStatus(status: Int): String = when (status) {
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
internal fun statusBarColor(status: Int): Color = when (status) {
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
internal fun StatsOverviewCard(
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
internal fun StatsProgressBarsCard(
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
internal fun StatsCard(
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
