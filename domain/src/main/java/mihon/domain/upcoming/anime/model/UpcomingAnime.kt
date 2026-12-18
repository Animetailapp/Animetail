package mihon.domain.upcoming.anime.model

import kotlinx.datetime.LocalDate
import tachiyomi.domain.entries.anime.model.Anime

/** A library anime with the day its next episode is expected. */
data class UpcomingAnime(val anime: Anime, val releaseDate: LocalDate)
