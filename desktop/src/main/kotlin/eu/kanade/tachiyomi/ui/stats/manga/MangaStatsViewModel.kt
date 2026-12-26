package eu.kanade.tachiyomi.ui.stats.manga

import com.animetail.desktop.data.DesktopDatabase
import com.animetail.desktop.data.MediaType
import eu.kanade.presentation.more.stats.StatsScreenState
import eu.kanade.presentation.more.stats.data.StatsData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MangaStatsViewModel(
    private val db: DesktopDatabase,
    private val downloadedCountProvider: () -> Int = { 0 },
    private val trackerCountProvider: () -> Int = { 0 },
) {
    private val _state = MutableStateFlow<StatsScreenState>(StatsScreenState.Loading)
    val state: StateFlow<StatsScreenState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val summary = db.computeStats(MediaType.MANGA)
        val localCount = summary.sourceCounts[0L] ?: 0
        _state.value = StatsScreenState.SuccessManga(
            overview = StatsData.MangaOverview(
                libraryMangaCount = summary.totalEntries,
                completedMangaCount = summary.completedEntries,
                totalReadDuration = summary.totalPagesRead * 1000L,
            ),
            titles = StatsData.MangaTitles(
                globalUpdateItemCount = summary.totalEntries - summary.completedEntries,
                startedMangaCount = summary.startedEntries,
                localMangaCount = localCount,
            ),
            chapters = StatsData.Chapters(
                totalChapterCount = summary.totalItems,
                readChapterCount = summary.consumedItems,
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
