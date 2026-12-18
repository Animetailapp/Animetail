package mihon.domain.upcoming.anime.interactor

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.animesource.model.SAnime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import mihon.domain.upcoming.anime.model.UpcomingAnime
import mihon.domain.upcoming.expectedReleaseDate
import tachiyomi.domain.entries.anime.repository.AnimeRepository
import tachiyomi.domain.items.episode.repository.EpisodeRepository
import kotlin.time.Clock

@Inject
class GetUpcomingAnime(
    private val animeRepository: AnimeRepository,
    private val episodeRepository: EpisodeRepository,
) {

    private val includedStatuses = setOf(
        SAnime.ONGOING.toLong(),
        SAnime.PUBLISHING_FINISHED.toLong(),
        SAnime.COMPLETED.toLong(),
        SAnime.UPCOMING.toLong(),
    )

    /** The library anime expected from today on, soonest first. */
    suspend fun subscribe(
        excludedCategories: List<Long>,
        includedCategories: List<Long>,
    ): Flow<List<UpcomingAnime>> {
        val timeZone = TimeZone.currentSystemDefault()
        val today = Clock.System.todayIn(timeZone)
        return combine(
            animeRepository.getUpcomingAnime(
                includedStatuses,
                excludedCategories = excludedCategories,
                includedCategories = includedCategories,
            ),
            episodeRepository.getLatestUploadsOfLibrary(),
        ) { library, latestUploads ->
            library
                .mapNotNull { anime ->
                    expectedReleaseDate(
                        latestUpload = latestUploads[anime.id] ?: 0L,
                        interval = anime.fetchInterval,
                        nextUpdate = anime.nextUpdate,
                        finished = anime.status == SAnime.COMPLETED.toLong(),
                        today = today,
                        timeZone = timeZone,
                    )?.let { UpcomingAnime(anime, it) }
                }
                .sortedWith(compareBy({ it.releaseDate }, { it.anime.title }))
        }
    }
}
