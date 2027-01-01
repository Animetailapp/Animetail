package eu.kanade.presentation.updates.anime

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveDone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animetail.desktop.core.AppSettings
import com.animetail.desktop.core.LibraryProgressBannerStyle
import com.animetail.desktop.data.CategoryItem
import com.animetail.desktop.data.ChapterItem
import com.animetail.desktop.data.EpisodeItem
import com.animetail.desktop.data.MediaEntry
import com.animetail.desktop.data.MediaStatus
import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.UpdateEntryItem
import com.animetail.desktop.data.getAllAiringTimesByEntryId
import com.animetail.desktop.data.getChapterItems
import com.animetail.desktop.data.getEpisodeItems
import com.animetail.desktop.download.DownloadStatus
import com.animetail.desktop.download.DownloadTask
import com.animetail.desktop.extensions.LibraryUpdateProgress
import com.animetail.desktop.extensions.SmartUpdateSchedule
import com.animetail.desktop.i18n.DesktopStrings
import com.animetail.desktop.i18n.LocalStrings
import com.animetail.desktop.i18n.stringRes
import com.animetail.desktop.player.CastPickerAndQueueDialog
import com.animetail.desktop.player.CastQueueItem
import com.animetail.desktop.player.CastSessionManager
import com.animetail.desktop.ui.DesktopAppState
import com.animetail.desktop.ui.DesktopRoute
import com.animetail.desktop.ui.components.CountPill
import com.animetail.desktop.ui.components.DesktopVerticalScrollbar
import com.animetail.desktop.ui.components.DotSeparatorText
import com.animetail.desktop.ui.components.EmptyState
import com.animetail.desktop.ui.components.ItemCoverSquare
import com.animetail.desktop.ui.components.ListGroupHeader
import com.animetail.desktop.ui.components.SearchTopAppBar
import com.animetail.desktop.ui.components.formatDuration
import com.animetail.desktop.ui.theme.DISABLED_ALPHA
import com.animetail.desktop.ui.theme.SECONDARY_ALPHA
import com.animetail.desktop.ui.theme.active
import eu.kanade.presentation.library.anime.SecretCategoryLock
import eu.kanade.presentation.updates.LibraryUpdateBanner
import eu.kanade.presentation.updates.UpdateTriState
import eu.kanade.presentation.updates.UpdatesFilterDialog
import eu.kanade.presentation.updates.UpdatesFilterState
import eu.kanade.presentation.updates.UpdatesSectionMode
import eu.kanade.presentation.updates.manga.MangaUpdatesUiItem
import eu.kanade.presentation.updates.matchesUpdateTriState
import mihon.feature.upcoming.anime.UpcomingAnimeScreen
import mihon.feature.upcoming.manga.UpcomingMangaScreen
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.FlipToBack
import tachiyomi.presentation.core.components.material.PullRefresh
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

data class UpcomingReleaseEntry(
    val entry: MediaEntry,
    val releaseDate: LocalDate,
    val airingTimeMillis: Long? = null,
    val episodeNumber: Int? = null,
    val isFromTracker: Boolean = false,
)

private const val RECENT_RELEASES_WINDOW = 5
private const val MISSED_RELEASES_LIMIT = 3
private const val COUR_EPISODES = 13
private const val MILLIS_PER_WEEK = 7L * 86_400_000L

/**
 * Computes release dates from [today] through [until] for [entry], matching Android commit #680:
 * - Finished entries (or entries that reached [total]) only show on [today] if their latest item came out today.
 * - For anime with a valid tracker airing time, places the exact episode on its exact airing day and repeats weekly
 *   up to [total] (or estimated 13-ep cour) through [until].
 * - Otherwise calculates the median gap between recent release days and repeats from the newest release day.
 */
fun computeUpcomingReleases(
    entry: MediaEntry,
    releases: List<Pair<Double, Long>>,
    total: Int?,
    today: LocalDate,
    until: LocalDate,
    zoneId: ZoneId = ZoneId.systemDefault(),
    nowMillis: Long = System.currentTimeMillis(),
    trackerAiringTimeRaw: Long = 0L,
    trackerNextEpisode: Int = 0,
): List<UpcomingReleaseEntry> {
    if (until.isBefore(today)) return emptyList()
    val releaseDays = releases
        .asSequence()
        .map { SmartUpdateSchedule.normalizeEpochMillis(it.second) }
        .filter { it > 0L }
        .map { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
        .distinct()
        .sortedDescending()
        .toList()
    val lastRelease = releaseDays.firstOrNull()
    val latestNum = releases.maxOfOrNull { it.first }?.toInt()?.coerceAtLeast(0) ?: 0
    val effectiveTotal = total?.takeIf { it > 0 } ?: if (entry.mediaType == MediaType.ANIME && latestNum > 0) {
        ((latestNum + COUR_EPISODES - 1) / COUR_EPISODES) * COUR_EPISODES
    } else {
        null
    }
    val remaining = effectiveTotal?.let { it - latestNum }
    val finished = entry.status == MediaStatus.COMPLETED || entry.status == MediaStatus.PUBLISHING_FINISHED

    if (finished || (total != null && total > 0 && remaining != null && remaining <= 0)) {
        return if (lastRelease == today) {
            listOf(
                UpcomingReleaseEntry(
                    entry = entry,
                    releaseDate = today,
                    episodeNumber = latestNum.takeIf { it > 0 },
                ),
            )
        } else {
            emptyList()
        }
    }

    val airingMillis = SmartUpdateSchedule.normalizeEpochMillis(trackerAiringTimeRaw)
    if (entry.mediaType == MediaType.ANIME && airingMillis > 0L) {
        val airingDate = Instant.ofEpochMilli(airingMillis).atZone(zoneId).toLocalDate()
        val maxItems = remaining?.coerceAtLeast(1) ?: Int.MAX_VALUE
        if (!airingDate.isAfter(until) && !airingDate.isBefore(today)) {
            val baseEp = trackerNextEpisode.takeIf { it > 0 } ?: (latestNum + 1).takeIf { it > 0 }
            val result = mutableListOf<UpcomingReleaseEntry>()
            var d = airingDate
            var t = airingMillis
            var offset = 0
            while (!d.isAfter(until) && result.size < maxItems) {
                result += UpcomingReleaseEntry(
                    entry = entry,
                    releaseDate = d,
                    airingTimeMillis = t,
                    episodeNumber = baseEp?.let { it + offset },
                    isFromTracker = true,
                )
                d = d.plusDays(7)
                t += MILLIS_PER_WEEK
                offset++
            }
            return result
        } else if (airingDate.isBefore(today) && airingMillis >= nowMillis - MILLIS_PER_WEEK) {
            val nextDate = airingDate.plusDays(7)
            if (!nextDate.isBefore(today) && !nextDate.isAfter(until)) {
                val baseEp = trackerNextEpisode.takeIf { it > 0 }?.let { it + 1 }
                    ?: (latestNum + 1).takeIf { it > 0 }
                return listOf(
                    UpcomingReleaseEntry(
                        entry = entry,
                        releaseDate = nextDate,
                        airingTimeMillis = airingMillis + MILLIS_PER_WEEK,
                        episodeNumber = baseEp,
                        isFromTracker = true,
                    ),
                )
            }
        }
    }

    val interval = computeMedianIntervalDays(releaseDays) ?: return emptyList()
    if (lastRelease == null || ChronoUnit.DAYS.between(lastRelease, today) > interval * (MISSED_RELEASES_LIMIT + 1)) {
        return emptyList()
    }
    if (remaining != null && remaining <= 0) return emptyList()

    val daysSinceRelease = ChronoUnit.DAYS.between(lastRelease, today).coerceAtLeast(0L).toInt()
    val steps = (daysSinceRelease + interval - 1) / interval
    var nextDate = lastRelease.plusDays((steps * interval).toLong())
    val maxItems = remaining ?: Int.MAX_VALUE
    val result = mutableListOf<UpcomingReleaseEntry>()
    var offset = 1
    while (!nextDate.isAfter(until) && result.size < maxItems) {
        result += UpcomingReleaseEntry(
            entry = entry,
            releaseDate = nextDate,
            episodeNumber = (latestNum + offset).takeIf { latestNum > 0 },
            isFromTracker = false,
        )
        nextDate = nextDate.plusDays(interval.toLong())
        offset++
    }
    return result
}

private fun computeMedianIntervalDays(releaseDaysDesc: List<LocalDate>): Int? {
    if (releaseDaysDesc.size < 2) return null
    val gaps = releaseDaysDesc.take(RECENT_RELEASES_WINDOW + 1)
        .zipWithNext { newer, older -> ChronoUnit.DAYS.between(older, newer).toInt() }
        .filter { it > 0 }
    if (gaps.isEmpty()) return null
    val regularGaps = gaps.filter { it > 1 }.ifEmpty { gaps }.sorted()
    return regularGaps[(regularGaps.size - 1) / 2]
}

/**
 * Formats an upcoming release date strictly in the active locale:
 * - Today -> `relative_time_today`
 * - Within 7 days -> `upcoming_relative_time` / localized weekday + short date
 * - Further out -> localized medium date (or custom user format)
 */
fun formatUpcomingDayLabel(
    date: LocalDate,
    strings: DesktopStrings,
    settings: AppSettings,
    today: LocalDate = LocalDate.now(),
): String {
    val diff = ChronoUnit.DAYS.between(today, date).toInt()
    return when {
        diff == 0 -> strings.getOrDefault("relative_time_today", "Today")

        diff == 1 -> {
            val weekday = date.format(DateTimeFormatter.ofPattern("EEEE", strings.locale))
                .replaceFirstChar { it.titlecase(strings.locale) }
            "${strings.getOrDefault("desktop_tomorrow", "Tomorrow")} · $weekday"
        }

        diff in 2..6 -> {
            date.format(DateTimeFormatter.ofPattern("EEEE, d MMM", strings.locale))
                .replaceFirstChar { it.titlecase(strings.locale) }
        }

        settings.dateFormat.isNotBlank() -> {
            runCatching { date.format(DateTimeFormatter.ofPattern(settings.dateFormat, strings.locale)) }
                .getOrElse {
                    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(strings.locale))
                }
        }

        else -> {
            date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(strings.locale))
        }
    }
}

/** Groups upcoming entries strictly by exact release date (ascending). */
fun groupUpcomingByDay(
    items: List<UpcomingReleaseEntry>,
): List<Pair<LocalDate, List<UpcomingReleaseEntry>>> =
    items.groupBy { it.releaseDate }
        .entries
        .sortedBy { it.key }
        .map { (date, list) ->
            date to list.sortedWith(
                compareBy<UpcomingReleaseEntry>(
                    { it.airingTimeMillis ?: Long.MAX_VALUE },
                    { it.entry.effectiveTitle.lowercase(Locale.ROOT) },
                ),
            )
        }

data class UpdateRowMeta(
    val entry: MediaEntry?,
    val episode: EpisodeItem? = null,
    val chapter: ChapterItem? = null,
    val isDownloaded: Boolean = false,
) {
    val isFillermark: Boolean get() = episode?.fillermark == true
}

@Composable
fun UpcomingEntryRow(
    item: UpcomingReleaseEntry,
    strings: DesktopStrings,
    settings: AppSettings,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    val nowMillis = System.currentTimeMillis()
    val timeText = if (settings.showNextEpisodeAiringTime) {
        item.airingTimeMillis?.takeIf { it > 0L }?.let { strings.formatTime(it, timeFormat = settings.timeFormat) }
    } else {
        null
    }
    val countdownText = if (settings.showNextEpisodeAiringTime) {
        item.airingTimeMillis?.takeIf { it > nowMillis }?.let {
            strings.formatRelativeDateTime(it, settings.dateFormat, true)
        }
    } else {
        null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(
                if (isHovered) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f) else Color.Transparent,
            )
            .hoverable(interaction)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ItemCoverSquare(
            url = item.entry.effectiveCoverUrl,
            contentDescription = item.entry.effectiveTitle,
            modifier = Modifier.size(46.dp),
        )
        Spacer(Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.entry.effectiveTitle,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (item.episodeNumber != null && item.episodeNumber > 0) {
                    val epLabel = if (item.entry.mediaType == MediaType.ANIME) {
                        strings.getOrDefault("desktop_episodes_short", "Ep %s", item.episodeNumber.toString())
                    } else {
                        strings.getOrDefault("desktop_chapters_short", "Ch %s", item.episodeNumber.toString())
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = epLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = MediaStatus.label(item.entry.status),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (timeText != null || countdownText != null) {
            Surface(
                color = if (item.isFromTracker) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = if (item.isFromTracker) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(14.dp),
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        if (countdownText != null) {
                            Text(
                                text = countdownText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (item.isFromTracker) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                            )
                        }
                        if (timeText != null) {
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 10.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UpdateEntryRow(
    item: UpdateEntryItem,
    meta: UpdateRowMeta?,
    downloadTask: DownloadTask?,
    selected: Boolean,
    selectionMode: Boolean,
    onToggleSelect: () -> Unit,
    onOpenDetail: () -> Unit,
    onPlayOrRead: () -> Unit,
    onToggleCompleted: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleFiller: () -> Unit,
    onCast: () -> Unit,
    onDownloadClick: () -> Unit,
) {
    val strings = LocalStrings.current
    val contentAlpha = if (item.completed) DISABLED_ALPHA else 1f
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    var menuExpanded by remember { mutableStateOf(false) }

    val rowBg = when {
        selected -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
        isHovered -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
        else -> Color.Transparent
    }
    val progressLabel = remember(item, strings) {
        if (item.mediaType == MediaType.ANIME) {
            if (item.lastSecondOrPage > 0L && item.totalSeconds > 0L) {
                "${formatDuration(item.lastSecondOrPage)} / ${formatDuration(item.totalSeconds)}"
            } else if (item.lastSecondOrPage > 0L) {
                formatDuration(item.lastSecondOrPage)
            } else {
                null
            }
        } else {
            if (item.lastSecondOrPage > 0L) {
                strings.getOrDefault("chapter_progress", "Page: %1\$d", (item.lastSecondOrPage + 1).toInt())
            } else {
                null
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(rowBg)
            .hoverable(interaction)
            .pointerInput(item.itemId) {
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
                onClick = { if (selectionMode) onToggleSelect() else onPlayOrRead() },
                onLongClick = onToggleSelect,
            )
            .padding(start = 16.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectionMode) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggleSelect() },
            )
            Spacer(Modifier.width(8.dp))
        }
        ItemCoverSquare(
            url = item.thumbnailUrl,
            contentDescription = item.entryTitle,
            modifier = Modifier
                .size(44.dp)
                .clickable { if (selectionMode) onToggleSelect() else onOpenDetail() },
        )
        Spacer(Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f).alpha(contentAlpha),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = item.entryTitle,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!item.completed) {
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
                if (item.bookmark) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = stringRes("action_filter_bookmarked", "Bookmarked"),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 4.dp).size(13.dp),
                    )
                }
                if (meta?.isFillermark == true) {
                    Icon(
                        imageVector = Icons.Default.Flag,
                        contentDescription = stringRes("filler", "Filler"),
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(end = 4.dp).size(13.dp),
                    )
                }
                Text(
                    text = item.itemName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = SECONDARY_ALPHA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!progressLabel.isNullOrBlank()) {
                    DotSeparatorText(color = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA))
                    Text(
                        text = progressLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_ALPHA),
                        maxLines = 1,
                    )
                }
            }
        }
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            when {
                downloadTask != null &&
                    (
                        downloadTask.status == DownloadStatus.DOWNLOADING ||
                            downloadTask.status == DownloadStatus.QUEUED
                        ) -> {
                    IconButton(onClick = onDownloadClick) {
                        if (downloadTask.status == DownloadStatus.DOWNLOADING && downloadTask.progress > 0f) {
                            CircularProgressIndicator(
                                progress = { downloadTask.progress },
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp),
                            )
                        } else {
                            CircularProgressIndicator(
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                meta?.isDownloaded == true -> {
                    IconButton(onClick = onDownloadClick) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = stringRes("label_downloaded", "Downloaded"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                else -> {
                    IconButton(onClick = onDownloadClick) {
                        Icon(
                            imageVector = if (downloadTask?.status == DownloadStatus.ERROR) {
                                Icons.Default.ErrorOutline
                            } else {
                                Icons.Default.Download
                            },
                            contentDescription = stringRes("action_download", "Download"),
                            tint = if (downloadTask?.status == DownloadStatus.ERROR) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = SECONDARY_ALPHA)
                            },
                        )
                    }
                }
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
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                DropdownMenuItem(
                    text = { Text(stringRes("action_open_in_browser", "Open")) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) },
                    onClick = {
                        menuExpanded = false
                        onOpenDetail()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            when {
                                item.mediaType == MediaType.ANIME && item.completed ->
                                    stringRes("action_mark_as_unseen", "Mark as unwatched")

                                item.mediaType == MediaType.ANIME ->
                                    stringRes("action_mark_as_seen", "Mark as watched")

                                item.completed ->
                                    stringRes("action_mark_as_unread", "Mark as unread")

                                else ->
                                    stringRes("action_mark_as_read", "Mark as read")
                            },
                        )
                    },
                    leadingIcon = {
                        Icon(
                            if (item.completed) Icons.Default.RemoveDone else Icons.Default.DoneAll,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleCompleted()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            if (item.mediaType == MediaType.ANIME) {
                                if (item.bookmark) {
                                    stringRes("action_remove_bookmark_episode", "Unbookmark episode")
                                } else {
                                    stringRes("action_bookmark_episode", "Bookmark episode")
                                }
                            } else {
                                if (item.bookmark) {
                                    stringRes("action_remove_bookmark", "Unbookmark chapter")
                                } else {
                                    stringRes("action_bookmark", "Bookmark chapter")
                                }
                            },
                        )
                    },
                    leadingIcon = {
                        Icon(
                            if (item.bookmark) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleBookmark()
                    },
                )
                if (item.mediaType == MediaType.ANIME) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (meta?.isFillermark == true) {
                                    stringRes("action_remove_fillermark_episode", "Unfillermark episode")
                                } else {
                                    stringRes("action_fillermark_episode", "Fillermark episode")
                                },
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onToggleFiller()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringRes("action_cast", "Send to Cast")) },
                        leadingIcon = { Icon(Icons.Default.Cast, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onCast()
                        },
                    )
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            if (meta?.isDownloaded == true) {
                                stringRes("action_delete", "Delete")
                            } else {
                                stringRes("action_download", "Download")
                            },
                        )
                    },
                    leadingIcon = {
                        Icon(
                            if (meta?.isDownloaded == true) Icons.Default.Delete else Icons.Default.Download,
                            contentDescription = null,
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDownloadClick()
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
fun groupUpdatesByDay(
    items: List<UpdateEntryItem>,
    settings: AppSettings,
    strings: DesktopStrings,
): List<Pair<String, List<UpdateEntryItem>>> {
    val map = linkedMapOf<String, MutableList<UpdateEntryItem>>()
    items.forEach { item ->
        val ts = if (item.dateFetch > 0L) item.dateFetch else item.dateUpload
        val label = if (ts <= 0L) {
            strings.getOrDefault("unknown", "Unknown")
        } else {
            strings.formatRelativeDate(
                timestampMillis = ts,
                dateFormat = settings.dateFormat,
                relativeEnabled = settings.relativeTimestamps,
            )
        }
        map.getOrPut(label) { mutableListOf() }.add(item)
    }
    return map.entries.map { it.key to it.value }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun UpdatesScreen(
    appState: DesktopAppState,
    initialType: MediaType = MediaType.ANIME,
    onSelectType: ((MediaType) -> Unit)? = null,
) {
    val strings = LocalStrings.current
    var activeType by remember(initialType) { mutableStateOf(initialType) }
    var sectionMode by remember { mutableStateOf(UpdatesSectionMode.RECENT) }
    var upcomingCalendarMode by remember { mutableStateOf(true) }
    var filterState by remember { mutableStateOf(UpdatesFilterState()) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var selectedItemIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var downloadRevision by remember { mutableStateOf(0) }
    var castQueueDialogItems by remember { mutableStateOf<List<CastQueueItem>?>(null) }

    val dbVersion by appState.sqlDelight.changes.collectAsState()
    val settings by appState.settingsStore.settings.collectAsState()
    val updateProgress by appState.libraryUpdater.progress.collectAsState()
    val downloadQueue by appState.downloadManager.queue.collectAsState()

    val categories = remember(dbVersion, activeType) {
        appState.sqlDelight.getCategories(activeType)
    }

    val rawUpdates = remember(dbVersion, activeType) {
        appState.sqlDelight.getRecentUpdates(activeType, 150, appState.extrasStore)
    }
    val secretUnlocked by SecretCategoryLock.unlocked.collectAsState()
    val secretCategoryIds = remember(dbVersion, activeType) {
        runCatching { appState.sqlDelight.getSecretCategoryIds(activeType) }.getOrDefault(emptySet())
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        SecretCategoryLock.onHomeTabShown("UPDATES")
    }

    val queueByKey = remember(downloadQueue) {
        downloadQueue.associateBy { "${it.mediaType.name}_${it.entryId}_${it.itemId}" }
    }

    val downloadStatusSignature = remember(downloadQueue) {
        downloadQueue.joinToString("|") { "${it.id}:${it.status.name}" }
    }

    val metaByItemId = remember(dbVersion, activeType, rawUpdates, downloadRevision, downloadStatusSignature) {
        val entryCache = mutableMapOf<Long, MediaEntry?>()
        val episodesCache = mutableMapOf<Long, Map<Long, EpisodeItem>>()
        val chaptersCache = mutableMapOf<Long, Map<Long, ChapterItem>>()
        rawUpdates.associate { item ->
            val entry = entryCache.getOrPut(item.entryId) {
                appState.sqlDelight.getEntryById(item.entryId, activeType, appState.extrasStore)
            }
            val meta = if (activeType == MediaType.ANIME) {
                val epMap = episodesCache.getOrPut(item.entryId) {
                    appState.sqlDelight.getEpisodeItems(item.entryId).associateBy { it.id }
                }
                val ep = epMap[item.itemId]
                val downloaded = entry != null && ep != null && appState.downloadManager.isEpisodeDownloaded(entry, ep)
                UpdateRowMeta(entry = entry, episode = ep, isDownloaded = downloaded)
            } else {
                val chMap = chaptersCache.getOrPut(item.entryId) {
                    appState.sqlDelight.getChapterItems(item.entryId).associateBy { it.id }
                }
                val ch = chMap[item.itemId]
                val downloaded = entry != null && ch != null && appState.downloadManager.isChapterDownloaded(entry, ch)
                UpdateRowMeta(entry = entry, chapter = ch, isDownloaded = downloaded)
            }
            item.itemId to meta
        }
    }

    val filteredUpdates = remember(rawUpdates, filterState, metaByItemId, secretUnlocked, secretCategoryIds) {
        rawUpdates.filter { item ->
            val meta = metaByItemId[item.itemId]
            val entry = meta?.entry
            if (!secretUnlocked && entry != null && SecretCategoryLock.isEntryLocked(entry, secretCategoryIds)) {
                return@filter false
            }
            val isDownloaded = meta?.isDownloaded == true
            val isUnread = !item.completed
            val isStarted = entry?.started == true
            if (!matchesUpdateTriState(filterState.downloaded, isDownloaded)) return@filter false
            if (!matchesUpdateTriState(filterState.unread, isUnread)) return@filter false
            if (!matchesUpdateTriState(filterState.started, isStarted)) return@filter false
            if (!matchesUpdateTriState(filterState.bookmarked, item.bookmark)) return@filter false
            if (filterState.excludeScanlators) {
                val scanlator = item.scanlator?.trim().orEmpty()
                if (scanlator.isNotEmpty() && scanlator.equals("excluded", ignoreCase = true)) {
                    return@filter false
                }
            }
            if (!filterState.matchesCategories(entry?.categoryIds.orEmpty())) return@filter false
            true
        }
    }

    val groupedUpdates = remember(filteredUpdates, settings.dateFormat, settings.relativeTimestamps, strings) {
        groupUpdatesByDay(filteredUpdates, settings, strings)
    }

    val upcomingGrouped =
        remember(dbVersion, activeType, filterState.includedCategoryIds, filterState.excludedCategoryIds) {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val until = today.plusDays(30)
            val nowMillis = System.currentTimeMillis()
            val airingTimes = runCatching {
                appState.sqlDelight.getAllAiringTimesByEntryId(activeType, appState.extrasStore)
            }.getOrDefault(emptyMap())
            val entries = appState.sqlDelight.getLibraryEntries(activeType, appState.extrasStore).filter { entry ->
                if (!secretUnlocked && SecretCategoryLock.isEntryLocked(entry, secretCategoryIds)) return@filter false
                if (!filterState.matchesCategories(entry.categoryIds)) return@filter false
                entry.status == MediaStatus.ONGOING ||
                    entry.status == MediaStatus.UPCOMING ||
                    entry.status == MediaStatus.COMPLETED ||
                    entry.status == MediaStatus.PUBLISHING_FINISHED ||
                    (airingTimes[entry.id]?.nextAiringTime ?: 0L) > 0L
            }
            val scheduled = entries.flatMap { entry ->
                val releases = if (activeType == MediaType.ANIME) {
                    appState.sqlDelight.getEpisodeItems(entry.id).map { ep ->
                        ep.episodeNumber to (
                            ep.dateUploadOverride.takeIf { it > 0L } ?: ep.dateUpload.takeIf { it > 0L } ?: ep.dateFetch
                            )
                    }
                } else {
                    appState.sqlDelight.getChapterItems(entry.id).map { ch ->
                        ch.chapterNumber to (
                            ch.dateUploadOverride.takeIf { it > 0L } ?: ch.dateUpload.takeIf { it > 0L } ?: ch.dateFetch
                            )
                    }
                }
                val total = appState.sqlDelight.getTracksByEntryId(entry.mediaType, entry.id)
                    .maxOfOrNull { it.totalCount.toInt() }
                val airing = airingTimes[entry.id]
                computeUpcomingReleases(
                    entry = entry,
                    releases = releases,
                    total = total?.takeIf { it > 0 },
                    today = today,
                    until = until,
                    zoneId = zone,
                    nowMillis = nowMillis,
                    trackerAiringTimeRaw = airing?.nextAiringTime ?: 0L,
                    trackerNextEpisode = airing?.nextAiringEpisode ?: 0,
                )
            }
            groupUpcomingByDay(scheduled)
        }

    val upcomingCount = remember(upcomingGrouped) { upcomingGrouped.sumOf { it.second.size } }

    val castUpdates: (List<UpdateEntryItem>) -> Unit = { items ->
        // Oldest update first so the Cast queue plays in release order (commit #678)
        val queueItems = items.asReversed().map { item ->
            val meta = metaByItemId[item.itemId]
            CastQueueItem(
                id = "upd_${item.mediaType.name}_${item.itemId}",
                title = item.entryTitle,
                subtitle = item.itemName,
                streamUrl = item.itemUrl,
                episodeId = item.itemId,
                entryId = item.entryId,
                durationSeconds = item.totalSeconds.toDouble(),
                coverUrl = meta?.entry?.effectiveCoverUrl ?: item.thumbnailUrl,
            )
        }
        if (queueItems.isNotEmpty()) {
            CastSessionManager.setDefaultSpeed(settings.castDefaultSpeed)
            CastSessionManager.enqueue(queueItems, replace = true, autoPlay = false)
            castQueueDialogItems = queueItems
            appState.showMessage(
                strings.getOrDefault(
                    "cast_episodes_sent",
                    "%1\$d of %2\$d episodes sent to the device",
                    queueItems.size,
                    queueItems.size,
                ),
            )
            selectedItemIds = emptySet()
        }
    }

    val isSelectionMode = sectionMode == UpdatesSectionMode.RECENT && selectedItemIds.isNotEmpty()
    val selectedItems = remember(filteredUpdates, selectedItemIds) {
        filteredUpdates.filter { it.itemId in selectedItemIds }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SearchTopAppBar(
            title = if (sectionMode == UpdatesSectionMode.UPCOMING) {
                stringRes("label_upcoming", "Upcoming")
            } else {
                stringRes("label_recent_updates", "Updates")
            },
            actionModeCount = if (isSelectionMode) selectedItemIds.size else 0,
            onCancelActionMode = { selectedItemIds = emptySet() },
            actionModeActions = {
                val allSelected = selectedItemIds.size == filteredUpdates.size && filteredUpdates.isNotEmpty()
                IconButton(
                    onClick = {
                        selectedItemIds = if (allSelected) {
                            emptySet()
                        } else {
                            filteredUpdates.mapTo(linkedSetOf()) { it.itemId }
                        }
                    },
                ) {
                    Icon(Icons.Default.SelectAll, contentDescription = stringRes("action_select_all", "Select all"))
                }
                IconButton(
                    onClick = {
                        val allIds = filteredUpdates.mapTo(linkedSetOf()) { it.itemId }
                        selectedItemIds = allIds - selectedItemIds
                    },
                ) {
                    Icon(
                        MaterialSymbols.Rounded.FlipToBack,
                        contentDescription = stringRes("action_select_inverse", "Select inverse"),
                    )
                }
                IconButton(
                    onClick = {
                        selectedItems.forEach { item ->
                            if (activeType == MediaType.ANIME) {
                                appState.sqlDelight.updateEpisodeById(item.itemId, seen = true)
                            } else {
                                appState.sqlDelight.updateChapterById(item.itemId, read = true)
                            }
                        }
                        selectedItemIds = emptySet()
                    },
                ) {
                    Icon(
                        Icons.Default.DoneAll,
                        contentDescription = if (activeType == MediaType.ANIME) {
                            stringRes("action_mark_as_seen", "Mark as watched")
                        } else {
                            stringRes("action_mark_as_read", "Mark as read")
                        },
                    )
                }
                IconButton(
                    onClick = {
                        selectedItems.forEach { item ->
                            if (activeType == MediaType.ANIME) {
                                appState.sqlDelight.updateEpisodeById(item.itemId, seen = false)
                            } else {
                                appState.sqlDelight.updateChapterById(item.itemId, read = false)
                            }
                        }
                        selectedItemIds = emptySet()
                    },
                ) {
                    Icon(
                        Icons.Default.RemoveDone,
                        contentDescription = if (activeType == MediaType.ANIME) {
                            stringRes("action_mark_as_unseen", "Mark as unwatched")
                        } else {
                            stringRes("action_mark_as_unread", "Mark as unread")
                        },
                    )
                }
                IconButton(
                    onClick = {
                        val mark = selectedItems.any { !it.bookmark }
                        selectedItems.forEach { item ->
                            if (activeType == MediaType.ANIME) {
                                appState.sqlDelight.updateEpisodeById(item.itemId, bookmark = mark)
                            } else {
                                appState.sqlDelight.updateChapterById(item.itemId, bookmark = mark)
                            }
                        }
                        selectedItemIds = emptySet()
                    },
                ) {
                    Icon(
                        Icons.Default.BookmarkBorder,
                        contentDescription = stringRes("action_filter_bookmarked", "Bookmark"),
                    )
                }
                if (activeType == MediaType.ANIME) {
                    if (selectedItems.size == 1) {
                        val single = selectedItems.first()
                        IconButton(
                            onClick = {
                                val entry = metaByItemId[single.itemId]?.entry
                                    ?: appState.sqlDelight.getEntryById(
                                        single.entryId,
                                        single.mediaType,
                                        appState.extrasStore,
                                    )
                                val ep = metaByItemId[single.itemId]?.episode
                                if (entry != null && ep != null) {
                                    appState.openVideoPicker(entry, ep, appState.sqlDelight.getEpisodeItems(entry.id))
                                    selectedItemIds = emptySet()
                                }
                            },
                        ) {
                            Icon(
                                Icons.Default.OpenInFull,
                                contentDescription = stringRes("action_play_externally", "Play externally"),
                            )
                        }
                    }
                    IconButton(onClick = { castUpdates(selectedItems) }) {
                        Icon(
                            Icons.Default.Cast,
                            contentDescription = stringRes("action_cast", "Send to Cast"),
                        )
                    }
                }
                IconButton(
                    onClick = {
                        val byEntry = selectedItems.groupBy { it.entryId }
                        var queuedCount = 0
                        byEntry.forEach { (entryId, items) ->
                            val entry = appState.sqlDelight.getEntryById(entryId, activeType, appState.extrasStore)
                                ?: return@forEach
                            if (activeType == MediaType.ANIME) {
                                val eps = items.mapNotNull { metaByItemId[it.itemId]?.episode }
                                if (eps.isNotEmpty()) {
                                    appState.downloadManager.enqueueEpisodes(entry, eps)
                                    queuedCount += eps.size
                                }
                            } else {
                                val chs = items.mapNotNull { metaByItemId[it.itemId]?.chapter }
                                if (chs.isNotEmpty()) {
                                    appState.downloadManager.enqueueChapters(entry, chs)
                                    queuedCount += chs.size
                                }
                            }
                        }
                        if (queuedCount > 0) {
                            appState.showMessage(
                                strings.getOrDefault("download_summary_queued", "%d queued", queuedCount),
                            )
                        }
                        selectedItemIds = emptySet()
                    },
                ) {
                    Icon(Icons.Default.Download, contentDescription = stringRes("action_download", "Download"))
                }
                IconButton(
                    onClick = {
                        var deleted = 0
                        selectedItems.forEach { item ->
                            val meta = metaByItemId[item.itemId] ?: return@forEach
                            val entry = meta.entry ?: return@forEach
                            val ok = if (activeType == MediaType.ANIME) {
                                meta.episode?.let { appState.downloadManager.deleteEpisodeDownload(entry, it) } == true
                            } else {
                                meta.chapter?.let { appState.downloadManager.deleteChapterDownload(entry, it) } == true
                            }
                            if (ok) deleted++
                        }
                        downloadRevision++
                        appState.showMessage(
                            if (deleted > 0) {
                                "$deleted · ${strings.getOrDefault("action_delete", "Delete")}"
                            } else {
                                strings.getOrDefault("no_results_found", "No results found")
                            },
                        )
                        selectedItemIds = emptySet()
                    },
                ) {
                    Icon(Icons.Default.Delete, contentDescription = stringRes("action_delete", "Delete"))
                }
            },
            actions = {
                IconButton(onClick = { showFilterDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = stringRes("action_filter", "Filter"),
                        tint = if (filterState.isActive) {
                            MaterialTheme.colorScheme.active
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
                if (updateProgress.isRunning) {
                    IconButton(onClick = { appState.libraryUpdater.stop() }) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = stringRes("action_cancel", "Cancel"),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                } else {
                    IconButton(
                        onClick = {
                            appState.libraryUpdater.startGlobalUpdate(activeType)
                            appState.showMessage(strings.getOrDefault("action_update_library", "Update library"))
                        },
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = stringRes("action_update_library", "Update library"),
                        )
                    }
                }
            },
        )

        PrimaryTabRow(
            selectedTabIndex = if (activeType == MediaType.ANIME) 0 else 1,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Tab(
                selected = activeType == MediaType.ANIME,
                onClick = {
                    activeType = MediaType.ANIME
                    selectedItemIds = emptySet()
                    filterState = filterState.copy(includedCategoryIds = emptySet(), excludedCategoryIds = emptySet())
                    onSelectType?.invoke(MediaType.ANIME)
                },
                text = { Text(stringRes("label_anime", "Anime")) },
            )
            Tab(
                selected = activeType == MediaType.MANGA,
                onClick = {
                    activeType = MediaType.MANGA
                    selectedItemIds = emptySet()
                    filterState = filterState.copy(includedCategoryIds = emptySet(), excludedCategoryIds = emptySet())
                    onSelectType?.invoke(MediaType.MANGA)
                },
                text = { Text(stringRes("label_manga", "Manga")) },
            )
        }

        // Sub-view selector: Recent Updates | Upcoming Release Calendar (commit #680)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = sectionMode == UpdatesSectionMode.RECENT,
                onClick = { sectionMode = UpdatesSectionMode.RECENT },
                leadingIcon = {
                    Icon(Icons.Default.NewReleases, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(stringRes("label_recent_updates", "Updates"))
                        CountPill(text = "${filteredUpdates.size}", fontSize = 10.sp)
                    }
                },
            )
            FilterChip(
                selected = sectionMode == UpdatesSectionMode.UPCOMING,
                onClick = {
                    sectionMode = UpdatesSectionMode.UPCOMING
                    selectedItemIds = emptySet()
                },
                leadingIcon = {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(stringRes("label_upcoming", "Upcoming"))
                        CountPill(text = "$upcomingCount", fontSize = 10.sp)
                    }
                },
            )
            if (sectionMode == UpdatesSectionMode.UPCOMING) {
                Spacer(Modifier.weight(1f))
                FilterChip(
                    selected = upcomingCalendarMode,
                    onClick = { upcomingCalendarMode = !upcomingCalendarMode },
                    leadingIcon = {
                        Icon(
                            imageVector = if (upcomingCalendarMode) {
                                Icons.Default.CalendarMonth
                            } else {
                                Icons.Default.Schedule
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = {
                        Text(
                            if (upcomingCalendarMode) {
                                stringRes("label_upcoming", "Upcoming")
                            } else {
                                stringRes("action_display_list", "List")
                            },
                        )
                    },
                )
            }
        }

        if (filterState.isActive) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (filterState.downloaded != UpdateTriState.OFF) {
                    val prefix = if (filterState.downloaded == UpdateTriState.EXCLUDE) "− " else ""
                    FilterChip(
                        selected = true,
                        onClick = { filterState = filterState.copy(downloaded = UpdateTriState.OFF) },
                        label = { Text("$prefix${stringRes("label_downloaded", "Downloaded")}") },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, Modifier.size(14.dp)) },
                    )
                }
                if (filterState.unread != UpdateTriState.OFF) {
                    val prefix = if (filterState.unread == UpdateTriState.EXCLUDE) "− " else ""
                    FilterChip(
                        selected = true,
                        onClick = { filterState = filterState.copy(unread = UpdateTriState.OFF) },
                        label = {
                            val lbl = if (activeType == MediaType.ANIME) {
                                stringRes("action_filter_unseen", "Unseen")
                            } else {
                                stringRes("action_filter_unread", "Unread")
                            }
                            Text("$prefix$lbl")
                        },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, Modifier.size(14.dp)) },
                    )
                }
                if (filterState.started != UpdateTriState.OFF) {
                    val prefix = if (filterState.started == UpdateTriState.EXCLUDE) "− " else ""
                    FilterChip(
                        selected = true,
                        onClick = { filterState = filterState.copy(started = UpdateTriState.OFF) },
                        label = { Text("$prefix${stringRes("label_started", "Started")}") },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, Modifier.size(14.dp)) },
                    )
                }
                if (filterState.bookmarked != UpdateTriState.OFF) {
                    val prefix = if (filterState.bookmarked == UpdateTriState.EXCLUDE) "− " else ""
                    FilterChip(
                        selected = true,
                        onClick = { filterState = filterState.copy(bookmarked = UpdateTriState.OFF) },
                        label = { Text("$prefix${stringRes("action_filter_bookmarked", "Bookmarked")}") },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, Modifier.size(14.dp)) },
                    )
                }
                if (filterState.excludeScanlators) {
                    FilterChip(
                        selected = true,
                        onClick = { filterState = filterState.copy(excludeScanlators = false) },
                        label = { Text(stringRes("action_filter_excluded_scanlators", "Filter excluded scanlators")) },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, Modifier.size(14.dp)) },
                    )
                }
                filterState.includedCategoryIds.forEach { catId ->
                    val name = if (catId == 0L) {
                        stringRes("label_default", "Default")
                    } else {
                        categories.firstOrNull { it.id == catId }?.name ?: stringRes("categories", "Category")
                    }
                    FilterChip(
                        selected = true,
                        onClick = {
                            filterState = filterState.copy(
                                includedCategoryIds = filterState.includedCategoryIds - catId,
                            )
                        },
                        label = { Text(name) },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, Modifier.size(14.dp)) },
                    )
                }
                filterState.excludedCategoryIds.forEach { catId ->
                    val name = if (catId == 0L) {
                        stringRes("label_default", "Default")
                    } else {
                        categories.firstOrNull { it.id == catId }?.name ?: stringRes("categories", "Category")
                    }
                    FilterChip(
                        selected = true,
                        onClick = {
                            filterState = filterState.copy(
                                excludedCategoryIds = filterState.excludedCategoryIds - catId,
                            )
                        },
                        label = { Text("− $name") },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, Modifier.size(14.dp)) },
                    )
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
        }

        if (sectionMode == UpdatesSectionMode.UPCOMING) {
            if (upcomingCalendarMode) {
                if (activeType == MediaType.ANIME) {
                    UpcomingAnimeScreen(
                        appState = appState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                } else {
                    UpcomingMangaScreen(
                        appState = appState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                }
            } else if (upcomingGrouped.isEmpty()) {
                EmptyState(
                    icon = Icons.Default.CalendarMonth,
                    title = stringRes("upcoming_guide", "Upcoming Guide"),
                    subtitle = stringRes("desktop_no_upcoming", "No upcoming releases scheduled"),
                )
            } else {
                val listState = rememberLazyListState()
                val today = remember { LocalDate.now() }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        upcomingGrouped.forEach { (date, itemsForDay) ->
                            val dayLabel = formatUpcomingDayLabel(date, strings, settings, today)
                            stickyHeader(key = "up_hdr_$date") {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        ListGroupHeader(text = dayLabel)
                                    }
                                }
                            }
                            items(
                                items = itemsForDay,
                                key = { "up_${it.entry.id}_${it.releaseDate}_${it.episodeNumber ?: 0}" },
                            ) { upItem ->
                                UpcomingEntryRow(
                                    item = upItem,
                                    strings = strings,
                                    settings = settings,
                                    onClick = { appState.push(DesktopRoute.Detail(upItem.entry)) },
                                )
                            }
                        }
                    }
                    DesktopVerticalScrollbar(listState)
                }
            }
        } else if (filteredUpdates.isEmpty()) {
            EmptyState(
                icon = Icons.Default.NewReleases,
                title = stringRes("information_no_recent", "No recent updates"),
                subtitle = if (filterState.isActive) {
                    stringRes("no_results_found", "No results found")
                } else {
                    ""
                },
                action = if (filterState.isActive) {
                    {
                        TextButton(onClick = { filterState = UpdatesFilterState() }) {
                            Text(stringRes("action_reset", "Reset"))
                        }
                    }
                } else {
                    null
                },
            )
        } else {
            val listState = rememberLazyListState()
            PullRefresh(
                refreshing = updateProgress.isRunning,
                enabled = !updateProgress.isRunning,
                onRefresh = { appState.libraryUpdater.startGlobalUpdate(activeType) },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        groupedUpdates.forEach { (dayLabel, itemsForDay) ->
                            stickyHeader(key = "header_$dayLabel") {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    ListGroupHeader(text = dayLabel)
                                }
                            }
                            items(itemsForDay, key = { "${it.mediaType.name}_${it.itemId}" }) { item ->
                                val meta = metaByItemId[item.itemId]
                                val task = queueByKey["${item.mediaType.name}_${item.entryId}_${item.itemId}"]
                                val isSelected = item.itemId in selectedItemIds
                                val onToggleSelect: () -> Unit = {
                                    selectedItemIds = if (isSelected) {
                                        selectedItemIds - item.itemId
                                    } else {
                                        selectedItemIds + item.itemId
                                    }
                                }
                                val onOpenDetail: () -> Unit = {
                                    val entry = meta?.entry
                                        ?: appState.sqlDelight.getEntryById(
                                            item.entryId,
                                            item.mediaType,
                                            appState.extrasStore,
                                        )
                                    if (entry != null) {
                                        appState.push(DesktopRoute.Detail(entry))
                                    }
                                }
                                val onPlayOrRead: () -> Unit = onPlay@{
                                    if (
                                        item.mediaType == MediaType.ANIME &&
                                        settings.castTappedEpisodes &&
                                        CastSessionManager.state.value.connectedDevice != null
                                    ) {
                                        castUpdates(listOf(item))
                                        return@onPlay
                                    }
                                    val entry = meta?.entry
                                        ?: appState.sqlDelight.getEntryById(
                                            item.entryId,
                                            item.mediaType,
                                            appState.extrasStore,
                                        )
                                    if (entry != null) {
                                        if (item.mediaType == MediaType.ANIME) {
                                            val eps = appState.sqlDelight.getEpisodeItems(entry.id)
                                            val ep = eps.firstOrNull { it.id == item.itemId }
                                            if (ep != null) {
                                                appState.openPlayer(entry, ep, eps)
                                            } else {
                                                appState.push(DesktopRoute.Detail(entry))
                                            }
                                        } else {
                                            val chs = appState.sqlDelight.getChapterItems(entry.id)
                                            val ch = chs.firstOrNull { it.id == item.itemId }
                                            if (ch != null) {
                                                appState.push(DesktopRoute.Reader(entry, ch, chs))
                                            } else {
                                                appState.push(DesktopRoute.Detail(entry))
                                            }
                                        }
                                    }
                                }
                                val onToggleCompleted: () -> Unit = {
                                    if (item.mediaType == MediaType.ANIME) {
                                        appState.sqlDelight.updateEpisodeById(item.itemId, seen = !item.completed)
                                    } else {
                                        appState.sqlDelight.updateChapterById(item.itemId, read = !item.completed)
                                    }
                                }
                                val onToggleBookmark: () -> Unit = {
                                    if (item.mediaType == MediaType.ANIME) {
                                        appState.sqlDelight.updateEpisodeById(item.itemId, bookmark = !item.bookmark)
                                    } else {
                                        appState.sqlDelight.updateChapterById(item.itemId, bookmark = !item.bookmark)
                                    }
                                }
                                val onDownloadClick: () -> Unit = onDl@{
                                    val entry = meta?.entry ?: return@onDl
                                    if (meta.isDownloaded) {
                                        val deleted = if (item.mediaType == MediaType.ANIME) {
                                            meta.episode?.let {
                                                appState.downloadManager.deleteEpisodeDownload(entry, it)
                                            } == true
                                        } else {
                                            meta.chapter?.let {
                                                appState.downloadManager.deleteChapterDownload(entry, it)
                                            } == true
                                        }
                                        if (deleted) {
                                            downloadRevision++
                                            appState.showMessage(strings.getOrDefault("action_delete", "Delete"))
                                        }
                                    } else if (task != null && task.status != DownloadStatus.ERROR) {
                                        appState.downloadManager.cancelTask(task.id)
                                        appState.showMessage(strings.getOrDefault("action_cancel", "Cancel"))
                                    } else {
                                        if (item.mediaType == MediaType.ANIME) {
                                            meta.episode?.let {
                                                appState.downloadManager.enqueueEpisodes(entry, listOf(it))
                                                val qLabel = strings.getOrDefault("download_state_queued", "Queued")
                                                appState.showMessage("$qLabel: ${it.name}")
                                            }
                                        } else {
                                            meta.chapter?.let {
                                                appState.downloadManager.enqueueChapters(entry, listOf(it))
                                                val qLabel = strings.getOrDefault("download_state_queued", "Queued")
                                                appState.showMessage("$qLabel: ${it.name}")
                                            }
                                        }
                                    }
                                }

                                if (item.mediaType == MediaType.ANIME) {
                                    AnimeUpdatesUiItem(
                                        item = item,
                                        meta = meta,
                                        downloadTask = task,
                                        selected = isSelected,
                                        selectionMode = isSelectionMode,
                                        onToggleSelect = onToggleSelect,
                                        onOpenDetail = onOpenDetail,
                                        onPlayOrRead = onPlayOrRead,
                                        onToggleCompleted = onToggleCompleted,
                                        onToggleBookmark = onToggleBookmark,
                                        onToggleFiller = {
                                            appState.sqlDelight.updateEpisodeById(
                                                item.itemId,
                                                fillermark = meta?.isFillermark != true,
                                            )
                                        },
                                        onCast = { castUpdates(listOf(item)) },
                                        onDownloadClick = onDownloadClick,
                                    )
                                } else {
                                    MangaUpdatesUiItem(
                                        item = item,
                                        meta = meta,
                                        downloadTask = task,
                                        selected = isSelected,
                                        selectionMode = isSelectionMode,
                                        onToggleSelect = onToggleSelect,
                                        onOpenDetail = onOpenDetail,
                                        onPlayOrRead = onPlayOrRead,
                                        onToggleCompleted = onToggleCompleted,
                                        onToggleBookmark = onToggleBookmark,
                                        onDownloadClick = onDownloadClick,
                                    )
                                }
                            }
                        }
                    }
                    DesktopVerticalScrollbar(listState)
                }
            }
        }
    }

    if (showFilterDialog) {
        UpdatesFilterDialog(
            activeType = activeType,
            initial = filterState,
            categories = categories,
            onApply = {
                filterState = it
                showFilterDialog = false
            },
            onReset = {
                filterState = UpdatesFilterState()
                showFilterDialog = false
            },
            onDismiss = { showFilterDialog = false },
        )
    }

    val pendingCastQueue = castQueueDialogItems
    if (pendingCastQueue != null) {
        CastPickerAndQueueDialog(
            onDismiss = { castQueueDialogItems = null },
            initialQueue = pendingCastQueue,
        )
    }
}
