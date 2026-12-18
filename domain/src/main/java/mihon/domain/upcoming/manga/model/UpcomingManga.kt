package mihon.domain.upcoming.manga.model

import kotlinx.datetime.LocalDate
import tachiyomi.domain.entries.manga.model.Manga

/** A library manga with the day its next chapter is expected. */
data class UpcomingManga(val manga: Manga, val releaseDate: LocalDate)
