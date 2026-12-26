package mihon.feature.upcoming.anime

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.updates.anime.computeUpcomingReleases
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

data class UpcomingAnimeScreenState(
    val selectedYearMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate? = null,
    val events: Map<LocalDate, Int> = emptyMap(),
    val items: List<UpcomingAnimeUIModel> = emptyList(),
)

class UpcomingAnimeViewModel(
    private val appState: DesktopAppState,
) {
    private val _state = MutableStateFlow(UpcomingAnimeScreenState())
    val state: StateFlow<UpcomingAnimeScreenState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val month = _state.value.selectedYearMonth
        val today = LocalDate.now()
        val start = minOf(today, month.atDay(1))
        val until = maxOf(today.plusDays(30), month.atEndOfMonth())
        val entries = appState.db.getLibraryEntries(MediaType.ANIME)
            .flatMap { entry ->
                val episodes = appState.db.getEpisodes(entry.id)
                val releases = episodes.map { it.episodeNumber to it.dateUpload }
                val total = appState.db.getTracks(entry.id).maxOfOrNull { it.totalCount }?.toInt()?.takeIf { it > 0 }
                computeUpcomingReleases(
                    entry = entry,
                    releases = releases,
                    total = total,
                    today = start,
                    until = until,
                )
            }
            .sortedWith(compareBy({ it.releaseDate }, { it.entry.title.lowercase() }))

        val counts = entries.groupingBy { it.releaseDate }.eachCount()
        val selectedDate = _state.value.selectedDate
        val filtered = if (selectedDate != null) {
            entries.filter { it.releaseDate == selectedDate }
        } else {
            entries
        }
        val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        val uiModels = buildList {
            filtered.groupBy { it.releaseDate }.forEach { (date, list) ->
                add(UpcomingAnimeUIModel.Header(date.format(formatter)))
                list.forEach { add(UpcomingAnimeUIModel.Item(it)) }
            }
        }
        _state.update {
            it.copy(
                events = counts,
                items = uiModels,
            )
        }
    }

    fun previousMonth() {
        _state.update { it.copy(selectedYearMonth = it.selectedYearMonth.minusMonths(1)) }
        refresh()
    }

    fun nextMonth() {
        _state.update { it.copy(selectedYearMonth = it.selectedYearMonth.plusMonths(1)) }
        refresh()
    }

    fun selectDate(date: LocalDate) {
        _state.update { current ->
            current.copy(selectedDate = if (current.selectedDate == date) null else date)
        }
        refresh()
    }
}
