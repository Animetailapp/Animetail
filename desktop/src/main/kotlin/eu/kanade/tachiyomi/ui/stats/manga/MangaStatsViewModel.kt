package eu.kanade.tachiyomi.ui.stats.manga

import com.animetail.desktop.data.AndroidSqlDelightStore
import com.animetail.desktop.data.DesktopExtrasStore
import com.animetail.desktop.data.MediaType
import eu.kanade.presentation.more.stats.StatsScreenState
import eu.kanade.presentation.more.stats.data.StatsData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MangaStatsViewModel(
    private val sqlDelight: AndroidSqlDelightStore,
    private val extrasStore: DesktopExtrasStore? = null,
    private val downloadedCountProvider: () -> Int = { 0 },
    private val trackerCountProvider: () -> Int = { 0 },
) {
    private val _state = MutableStateFlow<StatsScreenState>(StatsScreenState.Loading)
    val state: StateFlow<StatsScreenState> = _state.asStateFlow()

    private val _totalPagesRead = MutableStateFlow(0L)
    val totalPagesRead: StateFlow<Long> = _totalPagesRead.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val summary = sqlDelight.computeStats(MediaType.MANGA, extrasStore)
        val localCount = summary.sourceCounts[0L] ?: 0
        _totalPagesRead.value = summary.totalPagesRead
        _state.value = StatsScreenState.SuccessManga(
            overview = StatsData.MangaOverview(
                libraryMangaCount = summary.totalEntries,
                completedMangaCount = summary.completedEntries,
                totalReadDuration = 0L,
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
