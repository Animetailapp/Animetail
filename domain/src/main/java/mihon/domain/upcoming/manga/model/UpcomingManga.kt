package mihon.domain.upcoming.manga.model

import kotlinx.datetime.LocalDate
import tachiyomi.domain.entries.manga.model.Manga

/**
 * A library manga with a day its next chapter is expected.
 *
 * @property chapterNumber the chapter expected that day, or `null` when it can't be told.
 */
data class UpcomingManga(val manga: Manga, val releaseDate: LocalDate, val chapterNumber: Int?)
