package eu.kanade.tachiyomi.ui.stats.anime

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import eu.kanade.presentation.more.stats.StatsScreenState
import eu.kanade.presentation.more.stats.data.StatsData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AnimeStatsViewModel(
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore? = null,
    private val downloadedCountProvider: () -> Int = { 0 },
    private val trackerCountProvider: () -> Int = { 0 },
) {
    private val _state = MutableStateFlow<StatsScreenState>(StatsScreenState.Loading)
    val state: StateFlow<StatsScreenState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val summary = sqlDelight.computeStats(MediaType.ANIME, extrasStore)
        val localCount = summary.sourceCounts[0L] ?: 0
        _state.value = StatsScreenState.SuccessAnime(
            overview = StatsData.AnimeOverview(
                libraryAnimeCount = summary.totalEntries,
                completedAnimeCount = summary.completedEntries,
                totalSeenDuration = summary.totalWatchTimeSeconds * 1000L,
            ),
            titles = StatsData.AnimeTitles(
                globalUpdateItemCount = summary.totalEntries - summary.completedEntries,
                startedAnimeCount = summary.startedEntries,
                localAnimeCount = localCount,
            ),
            episodes = StatsData.Episodes(
                totalEpisodeCount = summary.totalItems,
                readEpisodeCount = summary.consumedItems,
                downloadCount = downloadedCountProvider(),
            ),
            trackers = StatsData.Trackers(
                trackedTitleCount = summary.totalTracked,
                meanScore = if (summary.totalTracked > 0) summary.meanScore else Double.NaN,
                trackerCount = trackerCountProvider(),
            ),
        )
    }
}
