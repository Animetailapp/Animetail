package com.animetail.desktop.ui.screens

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
import androidx.compose.material.icons.filled.FlipToFront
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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

import eu.kanade.presentation.updates.LibraryUpdateBanner as AndroidLibraryUpdateBanner
import eu.kanade.presentation.updates.anime.UpdatesScreen as AndroidUpdatesScreen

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
                    airingTimeMillis = if (offset == 0) t else t,
                    episodeNumber = baseEp?.let { it + offset },
                    isFromTracker = true,
                )
                d = d.plusDays(7)
                t += MILLIS_PER_WEEK
                offset++
            }
            return result
        } else if (airingDate.isBefore(today) && airingMillis >= nowMillis - MILLIS_PER_WEEK) {
            // Tracker airing time was just passed recently; show next week if still ongoing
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

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

@Composable
fun UpdatesScreen(appState: DesktopAppState) {
    AndroidUpdatesScreen(appState)
}

@Composable
fun LibraryUpdateBanner(
    progress: LibraryUpdateProgress,
    style: LibraryProgressBannerStyle,
    notifySkipped: Boolean,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AndroidLibraryUpdateBanner(progress, style, notifySkipped, onStop, modifier)
}
