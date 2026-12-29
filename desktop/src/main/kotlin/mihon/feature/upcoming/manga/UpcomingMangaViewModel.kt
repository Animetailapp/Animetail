package mihon.feature.upcoming.manga

import com.animetail.desktop.data.MediaType
import com.animetail.desktop.data.getChapterItems
import com.animetail.desktop.i18n.LocaleManager
import com.animetail.desktop.ui.DesktopAppState
import eu.kanade.presentation.updates.anime.computeUpcomingReleases
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

data class UpcomingMangaScreenState(
    val selectedYearMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate? = null,
    val events: Map<LocalDate, Int> = emptyMap(),
    val items: List<UpcomingMangaUIModel> = emptyList(),
)

class UpcomingMangaViewModel(
    private val appState: DesktopAppState,
) {
    private val _state = MutableStateFlow(UpcomingMangaScreenState())
    val state: StateFlow<UpcomingMangaScreenState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        val month = _state.value.selectedYearMonth
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val start = minOf(today, month.atDay(1))
        val until = maxOf(today.plusDays(30), month.atEndOfMonth())
        val nowMillis = System.currentTimeMillis()
        val entries = appState.sqlDelight.getLibraryEntries(MediaType.MANGA, appState.extrasStore)
            .flatMap { entry ->
                val chapters = appState.sqlDelight.getChapterItems(entry.id)
                val releases = chapters.map { ch ->
                    ch.chapterNumber to (
                        ch.dateUploadOverride.takeIf { it > 0L } ?: ch.dateUpload.takeIf { it > 0L } ?: ch.dateFetch
                        )
                }
                val total = appState.sqlDelight.getTracksByEntryId(MediaType.MANGA, entry.id)
                    .maxOfOrNull { it.totalCount }?.toInt()?.takeIf { it > 0 }
                computeUpcomingReleases(
                    entry = entry,
                    releases = releases,
                    total = total,
                    today = start,
                    until = until,
                    zoneId = zone,
                    nowMillis = nowMillis,
                )
            }
            .sortedWith(compareBy({ it.releaseDate }, { it.entry.effectiveTitle.lowercase() }))

        val counts = entries.groupingBy { it.releaseDate }.eachCount()
        val selectedDate = _state.value.selectedDate
        val filtered = if (selectedDate != null) {
            entries.filter { it.releaseDate == selectedDate }
        } else {
            entries
        }
        val locale = LocaleManager.currentStrings.value.locale
        val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        val uiModels = buildList {
            filtered.groupBy { it.releaseDate }.forEach { (date, list) ->
                add(UpcomingMangaUIModel.Header(date.format(formatter)))
                list.forEach { add(UpcomingMangaUIModel.Item(it)) }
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
