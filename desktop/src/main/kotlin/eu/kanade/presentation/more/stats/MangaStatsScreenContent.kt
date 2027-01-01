package eu.kanade.presentation.more.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.animetail.desktop.i18n.stringRes
import eu.kanade.presentation.more.formatWatchDuration
import eu.kanade.presentation.more.stats.components.StatsItem
import eu.kanade.presentation.more.stats.components.StatsOverviewItem
import eu.kanade.presentation.more.stats.data.StatsData
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.LocalLibrary
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.SectionCard
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.util.plus
import java.util.Locale

@Composable
fun MangaStatsScreenContent(
    state: StatsScreenState.SuccessManga,
    paddingValues: PaddingValues,
    totalPagesRead: Long? = null,
) {
    LazyColumn(
        contentPadding = paddingValues + PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        item {
            MangaOverviewSection(state.overview, totalPagesRead)
        }
        item {
            MangaTitlesStats(state.titles)
        }
        item {
            ChapterStats(state.chapters)
        }
        item {
            MangaTrackerStats(state.trackers)
        }
    }
}

@Composable
private fun LazyItemScope.MangaOverviewSection(
    data: StatsData.MangaOverview,
    totalPagesRead: Long?,
) {
    val none = stringRes("none", "None")
    val hasPagesOnly = data.totalReadDuration <= 0L && totalPagesRead != null
    val metricTitle = remember(data.totalReadDuration, totalPagesRead, none) {
        when {
            data.totalReadDuration > 0L -> formatWatchDuration(data.totalReadDuration / 1000L)
            totalPagesRead != null -> totalPagesRead.toString()
            else -> none
        }
    }
    val metricSubtitle = if (hasPagesOnly) {
        stringRes("label_read_duration", "Pages read")
    } else {
        stringRes("label_read_duration", "Read duration")
    }
    SectionCard(MR.strings.label_overview_section) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
        ) {
            StatsOverviewItem(
                title = data.libraryMangaCount.toString(),
                subtitle = stringRes("in_library", "In library"),
                icon = Icons.Outlined.CollectionsBookmark,
            )
            StatsOverviewItem(
                title = metricTitle,
                subtitle = metricSubtitle,
                icon = Icons.Outlined.Schedule,
            )
            StatsOverviewItem(
                title = data.completedMangaCount.toString(),
                subtitle = stringRes("label_completed_titles", "Completed"),
                icon = MaterialSymbols.Rounded.LocalLibrary,
            )
        }
    }
}

@Composable
private fun LazyItemScope.MangaTitlesStats(
    data: StatsData.MangaTitles,
) {
    SectionCard(MR.strings.label_titles_section) {
        Row {
            StatsItem(
                data.globalUpdateItemCount.toString(),
                stringRes("label_titles_in_global_update", "In global update"),
            )
            StatsItem(
                data.startedMangaCount.toString(),
                stringRes("label_started", "Started"),
            )
            StatsItem(
                data.localMangaCount.toString(),
                stringRes("label_local", "Local"),
            )
        }
    }
}

@Composable
private fun LazyItemScope.ChapterStats(
    data: StatsData.Chapters,
) {
    SectionCard(MR.strings.chapters) {
        Row {
            StatsItem(
                data.totalChapterCount.toString(),
                stringRes("label_total_chapters", "Total"),
            )
            StatsItem(
                data.readChapterCount.toString(),
                stringRes("label_read_chapters", "Read"),
            )
            StatsItem(
                data.downloadCount.toString(),
                stringRes("label_downloaded", "Downloaded"),
            )
        }
    }
}

@Composable
private fun LazyItemScope.MangaTrackerStats(
    data: StatsData.Trackers,
) {
    val notApplicable = stringRes("not_applicable", "N/A")
    val meanScoreStr = remember(data.trackedTitleCount, data.meanScore, notApplicable) {
        if (data.trackedTitleCount > 0 && !data.meanScore.isNaN()) {
            "%.2f ★".format(Locale.ENGLISH, data.meanScore)
        } else {
            notApplicable
        }
    }
    SectionCard(MR.strings.label_tracker_section) {
        Row {
            StatsItem(
                data.trackedTitleCount.toString(),
                stringRes("label_tracked_titles", "Tracked"),
            )
            StatsItem(
                meanScoreStr,
                stringRes("label_mean_score", "Mean score"),
            )
            StatsItem(
                data.trackerCount.toString(),
                stringRes("label_used", "Used"),
            )
        }
    }
}
