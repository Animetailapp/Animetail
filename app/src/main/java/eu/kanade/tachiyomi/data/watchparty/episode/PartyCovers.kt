package eu.kanade.tachiyomi.data.watchparty.episode

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.data.watchparty.room.PlannedAnime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import tachiyomi.domain.entries.anime.model.AnimeCover
import java.util.concurrent.ConcurrentHashMap

/** The covers of what others name in a room, found by this device, as nobody sends links. */
@Inject
@SingleIn(AppScope::class)
class PartyCovers(private val finder: PartyEpisodeFinder) {
    private val found = ConcurrentHashMap<PlannedAnime, AnimeCover>()
    private val searches = Semaphore(SEARCHES_AT_ONCE)
    private val searchedEverywhere = ConcurrentHashMap.newKeySet<String>()

    fun known(anime: PlannedAnime): AnimeCover? = found[anime]

    fun remember(anime: PlannedAnime, cover: AnimeCover) {
        found[anime] = cover
    }

    /** Null when it isn't in this device nor in the same source, or in the first ones when it isn't known. */
    suspend fun find(anime: PlannedAnime): AnimeCover? = searches.withPermit {
        found[anime] ?: look(anime)?.also { remember(anime, it) }
    }

    private suspend fun look(anime: PlannedAnime): AnimeCover? {
        val planned = finder.findPlanned(anime, chosenAnimeId = null) as? PartyEpisode.Planned
        if (planned != null || anime.sourceId != null) return planned?.cover
        // Many sources at once would be asked again each time the room is shown.
        if (!searchedEverywhere.add(anime.title)) return null
        return try {
            finder.findCover(anime.seriesTitle ?: anime.title)
        } catch (e: CancellationException) {
            searchedEverywhere -= anime.title
            throw e
        }
    }

    private companion object {
        const val SEARCHES_AT_ONCE = 3
    }
}
