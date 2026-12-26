package mihon.domain.upcoming.anime.model

import kotlinx.datetime.LocalDate
import tachiyomi.domain.entries.anime.model.Anime

/**
 * A library anime with a day its next episode is expected.
 *
 * @property episodeNumber the episode expected that day, or `null` when it can't be told.
 */
data class UpcomingAnime(val anime: Anime, val releaseDate: LocalDate, val episodeNumber: Int?)
