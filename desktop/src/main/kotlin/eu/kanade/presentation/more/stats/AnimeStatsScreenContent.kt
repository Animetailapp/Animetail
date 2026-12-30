package eu.kanade.presentation.more.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Schedule
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.LocalLibrary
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
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.SectionCard
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.util.plus
import java.util.Locale

@Composable
fun AnimeStatsScreenContent(
    state: StatsScreenState.SuccessAnime,
    paddingValues: PaddingValues,
) {
    val statListState = rememberLazyListState()
    LazyColumn(
        state = statListState,
        contentPadding = paddingValues + PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        item {
            AnimeOverviewSection(state.overview)
        }
        item {
            AnimeTitlesStats(state.titles)
        }
        item {
            EpisodeStats(state.episodes)
        }
        item {
            AnimeTrackerStats(state.trackers)
        }
    }
}

@Composable
private fun LazyItemScope.AnimeOverviewSection(
    data: StatsData.AnimeOverview,
) {
    val none = stringRes("none", "None")
    val seenDurationString = remember(data.totalSeenDuration, none) {
        if (data.totalSeenDuration <= 0L) {
            none
        } else {
            formatWatchDuration(data.totalSeenDuration / 1000L)
        }
    }
    SectionCard(MR.strings.label_overview_section) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
        ) {
            StatsOverviewItem(
                title = data.libraryAnimeCount.toString(),
                subtitle = stringRes("in_library", "In library"),
                icon = Icons.Outlined.CollectionsBookmark,
            )
            StatsOverviewItem(
                title = seenDurationString,
                subtitle = stringRes("label_watched_duration", "Watch duration"),
                icon = Icons.Outlined.Schedule,
            )
            StatsOverviewItem(
                title = data.completedAnimeCount.toString(),
                subtitle = stringRes("label_completed_titles", "Completed"),
                icon = MaterialSymbols.Rounded.LocalLibrary,
            )
        }
    }
}

@Composable
private fun LazyItemScope.AnimeTitlesStats(
    data: StatsData.AnimeTitles,
) {
    SectionCard(MR.strings.label_titles_section) {
        Row {
            StatsItem(
                data.globalUpdateItemCount.toString(),
                stringRes("label_titles_in_global_update", "In global update"),
            )
            StatsItem(
                data.startedAnimeCount.toString(),
                stringRes("label_started", "Started"),
            )
            StatsItem(
                data.localAnimeCount.toString(),
                stringRes("label_local", "Local"),
            )
        }
    }
}

@Composable
private fun LazyItemScope.EpisodeStats(
    data: StatsData.Episodes,
) {
    SectionCard(AYMR.strings.episodes) {
        Row {
            StatsItem(
                data.totalEpisodeCount.toString(),
                stringRes("label_total_chapters", "Total"),
            )
            StatsItem(
                data.readEpisodeCount.toString(),
                stringRes("label_watched_episodes", "Watched"),
            )
            StatsItem(
                data.downloadCount.toString(),
                stringRes("label_downloaded", "Downloaded"),
            )
        }
    }
}

@Composable
private fun LazyItemScope.AnimeTrackerStats(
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
